package WildLifeRescue;

public enum AnimalCondition {
    INJURED("injured"),
    TRAPPED("trapped"),
    DISPLACED("displaced"),
    ABANDONED("abandoned");

    private final String label;

    AnimalCondition(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}