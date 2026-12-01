package WildLifeRescue;

public class Reptile extends Animal{
    public Reptile(AnimalCondition condition){
        super(condition);
    }

    @Override
    public String getAnimalType() {
        return "Reptile";
    }
}
