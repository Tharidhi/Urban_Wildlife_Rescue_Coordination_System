public class Reptile extends Animal{
    public Reptile(AnimalCondition condition){
        super(condition);
    }

    @Override
    public AnimalType getAnimalType(){
        return AnimalType.REPTILE;
    }

    @Override
    public int getRiskFactor(){
        return 4;
    }

    @Override
    protected String getHandlingSkill(){
        return "reptile handling";
    }
}
