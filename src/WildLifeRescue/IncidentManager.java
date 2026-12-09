package WildLifeRescue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class IncidentManager {

    private final List<RescueIncident> incidents = new ArrayList<>();
    private final PriorityCalculator calculator = new PriorityCalculator();
    private int nextIncidentNumber = 1;
    private final List<RescueTeam> teams = new ArrayList<>();
    private final TeamMatcher matcher = new TeamMatcher();

    private final FileManager fileManager;
    private boolean teamsDirty;
    private boolean incidentsDirty;

    // In-memory mode for previous tests
    public IncidentManager() {
        fileManager = null;
    }

    // Persistent mode for the application
    public IncidentManager(FileManager fileManager) throws IOException {
        if (fileManager == null) {
            throw new IllegalArgumentException("File manager is required.");
        }
        this.fileManager = fileManager;
        loadData();
    }

    private void loadData() throws IOException {
        List<RescueTeam> loadedTeams = fileManager.loadTeams();
        List<RescueIncident> loadedIncidents = fileManager.loadIncidents(loadedTeams);

        int highestNumber = 0;
        for (RescueIncident incident : loadedIncidents) {
            String id = incident.getIncidentId();
            try {
                if (!id.matches("INC[0-9]+")) {
                    throw new IllegalArgumentException("Invalid ID format.");
                }
                int number = Integer.parseInt(id.substring(3));
                if (number <= 0 || number == Integer.MAX_VALUE ||
                        !id.equals(String.format(Locale.ROOT, "INC%03d", number))) {
                    throw new IllegalArgumentException("Invalid incident number.");
                }
                highestNumber = Math.max(highestNumber, number);
            } catch (IllegalArgumentException e) {
                throw new IOException("Invalid saved incident ID: " + id, e);
            }
        }

        teams.addAll(loadedTeams);
        incidents.addAll(loadedIncidents);
        nextIncidentNumber = highestNumber + 1;
    }

    // Retry pending writes after a storage failure.
    public synchronized void saveData() {
        if (fileManager == null) {
            return;
        }
        try {
            if (teamsDirty) {
                fileManager.saveTeams(teams);
                teamsDirty = false;
            }
            if (incidentsDirty) {
                fileManager.saveIncidents(incidents);
                incidentsDirty = false;
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException(
                    "Change exists in memory but could not be saved. " +
                            "Retry saveData() before making more changes: " + e.getMessage(), e);
        }
    }

    private void ensureSaved() {
        if (teamsDirty || incidentsDirty) {
            throw new IllegalStateException("Unsaved changes exist. Retry saveData() first.");
        }
    }

    private void saveTeamChanges() {
        if (fileManager != null) {
            teamsDirty = true;
            saveData();
        }
    }

    private void saveIncidentChanges() {
        if (fileManager != null) {
            incidentsDirty = true;
            saveData();
        }
    }

    public String reportIncident(RescueIncident incident) {
        // Calculate from the incident's unchanged request fields, outside the lock.
        int score = calculator.calculateScore(incident);
        PriorityLevel level = calculator.classifyPriority(score);
        return commitIncident(incident, score, level);
    }

    private synchronized String commitIncident(RescueIncident incident,
                                               int score, PriorityLevel level) {
        ensureSaved();
        validateIncident(incident);
        if (fileManager != null) {
            fileManager.validateIncidentFields(incident);
        }
        String id = generateIncidentId();
        incident.setIncidentId(id);
        incident.setPriority(score, level);
        incidents.add(incident);
        saveIncidentChanges();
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
        if (nextIncidentNumber == Integer.MAX_VALUE) {
            throw new IllegalStateException("Incident ID limit reached.");
        }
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
        ensureSaved();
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

        if (fileManager != null) {
            fileManager.validateTeamFields(team);
        }
        teams.add(team);
        saveTeamChanges();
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
        ensureSaved();
        RescueIncident incident = viewIncident(incidentId);
        RescueTeam team = findRescueTeam(teamId);
        if (incident.getStatus() != IncidentStatus.Pending) {
            throw new IllegalStateException("Incident is not pending assignment.");
        }

        if (!matcher.isSuitable(incident, team)) {
            throw new IllegalStateException("Selected team is not suitable or available.");
        }
        incident.assignTeam(team);
        saveIncidentChanges();
    }

    public synchronized void updateIncidentStatus(
            String incidentId, IncidentStatus newStatus) {
        ensureSaved();

        RescueIncident incident = viewIncident(incidentId);

        incident.updateStatus(newStatus);
        saveIncidentChanges();
    }

    public synchronized void updateTeamIncidentStatus(String teamId, String incidentId, IncidentStatus newStatus) {
        ensureSaved();
        RescueTeam team = findRescueTeam(teamId);
        RescueIncident incident = viewIncident(incidentId);
        if (incident.getAssignedTeam() != team) {
            throw new IllegalStateException("This incident is not assigned to your team.");
        }
        incident.updateStatus(newStatus);
        saveIncidentChanges();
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

    // Take a stable snapshot, then perform matching outside the manager lock.
    public List<String> searchAvailableTeamIds(String incidentId) {
        RescueIncident incident;
        List<RescueTeam> snapshots = new ArrayList<>();

        synchronized (this) {
            incident = viewIncident(incidentId);
            if (incident.getStatus() != IncidentStatus.Pending) {
                throw new IllegalStateException("Incident is not pending assignment.");
            }
            for (RescueTeam team : teams) {
                if (team.isAvailable()) {
                    // A matching-only copy: capacity represents free slots.
                    snapshots.add(new RescueTeam(
                            team.getTeamID(), team.getTeamMembers(),
                            team.getAnimalCategories(), team.getEquipments(),
                            team.getLocation(), TeamStatus.Available,
                            team.getMaxCapacity() - team.getCurrentWorkLoad(),
                            team.getRescueSkills()));
                }
            }
        }

        List<String> ids = new ArrayList<>();
        for (RescueTeam team : matcher.findSuitableTeams(incident, snapshots)) {
            ids.add(team.getTeamID());
        }
        return ids;
    }

    public synchronized String generateRescueReport() {
        return new RescueReportGenerator().generate(viewIncidents());
    }
}
