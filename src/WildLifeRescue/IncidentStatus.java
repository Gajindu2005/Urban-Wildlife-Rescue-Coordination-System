package WildLifeRescue;

public enum IncidentStatus {
    Pending("pending"),
    Assigned("assigned"),
    InProgress("in progress"),
    Resolved("resolved");

    private final String label;

    IncidentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}