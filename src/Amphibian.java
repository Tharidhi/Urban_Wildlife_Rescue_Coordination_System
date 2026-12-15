public class Amphibian extends Animal{
    public Amphibian(AnimalCondition condition){
        super(condition);
    }
    @Override
    public AnimalType getAnimalType(){
        return AnimalType.AMPHIBIAN;
    }
    @Override
    public int getRiskFactor(){
        return 1;
    }

    @Override
    protected String getHandlingSkill(){
        return "amphibian handling";
    }
}
