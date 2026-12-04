package WildLifeRescue;

public enum PriorityLevel {
    Low("low"),
    Medium("medium"),
    High("high"),
    Critical("critical");

    private final String label;

    PriorityLevel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}