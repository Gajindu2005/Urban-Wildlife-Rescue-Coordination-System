package WildLifeRescue;

public class Bird extends Animal{
    public Bird(AnimalCondition condition){
        super(condition);
    }

    @Override
    public String getAnimalType() {
        return "Bird";
    }
}
