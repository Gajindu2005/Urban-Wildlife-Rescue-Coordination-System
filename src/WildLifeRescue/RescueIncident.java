package WildLifeRescue;

import java.util.ArrayList;
import java.util.List;

public class RescueIncident {

    private String incidentId;
    private Animal animal;
    private Reporter reporter;
    private String location;
    private int numberOfAnimals;
    private boolean immediateDanger;
    private int environmentalRisk;

    private List<String> requiredSkills;
    private List<String> requiredEquipment;

    private int priorityScore;
    private PriorityLevel priorityLevel;
    private IncidentStatus status;

    private RescueTeam assignedTeam;

    public RescueIncident(Animal animal, Reporter reporter, String location, int count, boolean danger, int risk, List<String> skills, List<String> equipment) {

        if (animal == null) {
            throw new IllegalArgumentException(
                    "Animal information is required."
            );
        }

        if (reporter == null) {
            throw new IllegalArgumentException(
                    "Reporter information is required."
            );
        }

        if (location == null || location.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Incident location is required."
            );
        }

        if (count <= 0) {
            throw new IllegalArgumentException(
                    "Number of animals must be greater than zero."
            );
        }

        if (risk < 0 || risk > 3) {
            throw new IllegalArgumentException(
                    "Environmental risk must be between 0 and 3."
            );
        }

        this.animal = animal;
        this.reporter = reporter;
        this.location = location.trim();
        this.numberOfAnimals = count;
        this.immediateDanger = danger;
        this.environmentalRisk = risk;

        this.requiredSkills = validateRequirements(skills);
        this.requiredEquipment = validateRequirements(equipment);

        this.incidentId = null;
        this.priorityScore = 0;
        this.priorityLevel = null;
        this.status = IncidentStatus.Pending;
        this.assignedTeam = null;
    }

    private List<String> validateRequirements(List<String> requirements) {

        if (requirements == null) {
            throw new IllegalArgumentException(
                    "Requirements list cannot be null."
            );
        }

        List<String> validated = new ArrayList<>();

        for (String requirement : requirements) {

            if (requirement == null ||
                    requirement.trim().isEmpty()) {

                throw new IllegalArgumentException(
                        "Requirement cannot be empty."
                );
            }

            validated.add(requirement.trim());
        }

        return validated;
    }

    void setIncidentId(String id) {

        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Incident ID is required."
            );
        }

        if (incidentId != null) {
            throw new IllegalStateException(
                    "Incident ID cannot be changed."
            );
        }

        this.incidentId = id.trim();
    }

    void setPriority(int score, PriorityLevel level) {

        if (score < 0 || level == null) {
            throw new IllegalArgumentException(
                    "Invalid priority information."
            );
        }

        this.priorityScore = score;
        this.priorityLevel = level;
    }

    void assignTeam(RescueTeam team) {

        if (team == null) {
            throw new IllegalArgumentException(
                    "Rescue team is required."
            );
        }

        if (status != IncidentStatus.Pending) {
            throw new IllegalStateException(
                    "Incident is not pending assignment."
            );
        }

        if (!team.isAvailable()) {
            throw new IllegalStateException(
                    "Rescue team is not available."
            );
        }

        team.AddAssignment();
        this.assignedTeam = team;
        this.status = IncidentStatus.Assigned;
    }

    void updateStatus(IncidentStatus newStatus) {

        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "Incident status is required."
            );
        }

        if (status == IncidentStatus.Assigned &&
                newStatus == IncidentStatus.InProgress) {

            this.status = newStatus;

        } else if (status == IncidentStatus.InProgress &&
                newStatus == IncidentStatus.Resolved) {

            if (assignedTeam != null) {
                assignedTeam.CompleteAssignment();
            }
            this.status = newStatus;

        } else {

            throw new IllegalStateException(
                    "Invalid incident status transition."
            );
        }
    }

    // Restore a saved assignment without counting resolved incidents as active.
    void restoreAssignment(RescueTeam team, IncidentStatus savedStatus) {
        if (status != IncidentStatus.Pending || assignedTeam != null) {
            throw new IllegalStateException("Incident already has an assignment.");
        }

        if (savedStatus == null || (savedStatus == IncidentStatus.Pending && team != null) || (savedStatus != IncidentStatus.Pending && team == null)) {
            throw new IllegalArgumentException("Invalid saved assignment.");
        }

        if (savedStatus == IncidentStatus.Assigned || savedStatus == IncidentStatus.InProgress) {
            team.AddAssignment();
        }
        this.assignedTeam = team;
        this.status = savedStatus;
    }

    public String getIncidentId() {
        return incidentId;
    }

    public Animal getAnimal() {
        return animal;
    }

    public Reporter getReporter() {
        return reporter;
    }

    public String getLocation() {
        return location;
    }

    public int getNumberOfAnimals() {
        return numberOfAnimals;
    }

    public boolean isImmediateDanger() {
        return immediateDanger;
    }

    public int getEnvironmentalRisk() {
        return environmentalRisk;
    }

    public List<String> getRequiredSkills() {
        return new ArrayList<>(requiredSkills);
    }

    public List<String> getRequiredEquipment() {
        return new ArrayList<>(requiredEquipment);
    }

    public int getPriorityScore() {
        return priorityScore;
    }

    public PriorityLevel getPriorityLevel() {
        return priorityLevel;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public RescueTeam getAssignedTeam() {
        return assignedTeam;
    }
}