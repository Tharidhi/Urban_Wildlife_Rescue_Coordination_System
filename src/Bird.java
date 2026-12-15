public class Bird extends Animal{
    public Bird(AnimalCondition condition){
        super(condition);
    }

    @Override
    public AnimalType getAnimalType(){
        return AnimalType.BIRD;
    }
    @Override
    public int getRiskFactor(){
        return 2;
    }

    @Override
    protected String getHandlingSkill(){
        return "bird missing";
    }
}
