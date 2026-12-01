package WildLifeRescue;

public abstract class Animal {
    private AnimalCondition condition;

    protected Animal(AnimalCondition condition){
        if(condition == null){
            throw new IllegalArgumentException("Condition cannot be empty");
        }
        this.condition = condition;
    }

    public AnimalCondition getCondition() {
        return condition;
    }

    public abstract String getAnimalType();
}
