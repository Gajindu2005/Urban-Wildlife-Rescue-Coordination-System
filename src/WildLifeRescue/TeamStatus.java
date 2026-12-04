package WildLifeRescue;

public enum TeamStatus {
    Available("available"),
    OnDuty("on duty"),
    Unavailable("unavailable");

    private final String label;

    TeamStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}