package WildLifeRescue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class IncidentManager {

    private final List<RescueIncident> incidents;
    private final PriorityCalculator calculator;
    private int nextIncidentNumber;
    private final List<RescueTeam> teams;
    private final TeamMatcher matcher;

    public IncidentManager() {
        incidents = new ArrayList<>();
        calculator = new PriorityCalculator();
        nextIncidentNumber = 1;
        teams = new ArrayList<>();
        matcher = new TeamMatcher();
    }

    public String reportIncident(RescueIncident incident) {
        return commitIncident(incident);
    }

    private synchronized String commitIncident(RescueIncident incident) {
        validateIncident(incident);
        int score = calculator.calculateScore(incident);
        PriorityLevel level = calculator.classifyPriority(score);
        String id = generateIncidentId();
        incident.setIncidentId(id);
        incident.setPriority(score, level);
        incidents.add(incident);
        return id;
    }

    private void validateIncident(RescueIncident incident) {
        if (incident == null) {
            throw new IllegalArgumentException("Incident cannot be null.");
        }

        if (incident.getIncidentId() != null) {
            throw new IllegalStateException("Incident has already been registered or has an ID.");
        }

        if (incident.getStatus() != IncidentStatus.Pending) {
            throw new IllegalStateException("New incidents must be pending assignment.");
        }
    }

    private String generateIncidentId() {
        String id = String.format(Locale.ROOT, "INC%03d", nextIncidentNumber);
        nextIncidentNumber++;
        return id;
    }

    public synchronized RescueIncident viewIncident(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Incident ID is required.");
        }

        for (RescueIncident incident : incidents) {
            if (incident.getIncidentId().equalsIgnoreCase(id.trim())) {
                return incident;
            }
        }
        throw new IllegalArgumentException("Incident not found: " + id);
    }

    public synchronized List<RescueIncident> viewIncidents() {

        List<RescueIncident> sorted = new ArrayList<>(incidents);
        sorted.sort((first, second) -> Integer.compare(second.getPriorityScore(), first.getPriorityScore()));
        return sorted;
    }

    public synchronized void registerRescueTeam(RescueTeam team) {
        if (team == null) {
            throw new IllegalArgumentException("Rescue team is required.");
        }

        for (RescueTeam existingTeam : teams) {
            if (existingTeam.getTeamID().equalsIgnoreCase(team.getTeamID())) {
                throw new IllegalArgumentException("Team ID already exists: " + team.getTeamID());
            }
        }

        if (team.getStatus() == TeamStatus.OnDuty ||
                team.getCurrentWorkLoad() != 0) {
            throw new IllegalArgumentException("A new team must have no active assignments.");
        }

        teams.add(team);
    }

    public synchronized List<RescueTeam> viewRescueTeams() {
        return new ArrayList<>(teams);
    }

    public synchronized RescueTeam findRescueTeam(String id) {

        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Team ID is required.");
        }

        for (RescueTeam team : teams) {
            if (team.getTeamID().equalsIgnoreCase(id.trim())) {
                return team;
            }
        }
        throw new IllegalArgumentException("Rescue team not found: " + id);
    }

    public synchronized List<RescueTeam> searchAvailableTeams(String incidentId) {
        RescueIncident incident = viewIncident(incidentId);
        if (incident.getStatus() != IncidentStatus.Pending) {
            throw new IllegalStateException("Incident is not pending assignment.");
        }
        return matcher.findSuitableTeams(incident, teams);
    }

    public synchronized void assignRescueTeam(String incidentId, String teamId) {
        RescueIncident incident = viewIncident(incidentId);
        RescueTeam team = findRescueTeam(teamId);
        if (incident.getStatus() != IncidentStatus.Pending) {
            throw new IllegalStateException("Incident is not pending assignment.");
        }

        if (!matcher.isSuitable(incident, team)) {
            throw new IllegalStateException("Selected team is not suitable or available.");
        }
        incident.assignTeam(team);
    }

    public synchronized void updateIncidentStatus(
            String incidentId, IncidentStatus newStatus) {

        RescueIncident incident = viewIncident(incidentId);

        incident.updateStatus(newStatus);
    }

    public synchronized void updateTeamIncidentStatus(String teamId, String incidentId, IncidentStatus newStatus) {
        RescueTeam team = findRescueTeam(teamId);
        RescueIncident incident = viewIncident(incidentId);
        if (incident.getAssignedTeam() != team) {
            throw new IllegalStateException("This incident is not assigned to your team.");
        }
        incident.updateStatus(newStatus);
    }

    public synchronized List<RescueIncident> viewTeamIncidents(String teamId) {
        RescueTeam team = findRescueTeam(teamId);
        List<RescueIncident> teamIncidents = new ArrayList<>();
        for (RescueIncident incident : viewIncidents()) {
            if (incident.getAssignedTeam() == team) {
                teamIncidents.add(incident);
            }
        }
        return teamIncidents;
    }
}
