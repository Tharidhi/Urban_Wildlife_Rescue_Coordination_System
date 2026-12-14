public class Mammal extends Animal{
    public Mammal(animlaCondition condition){
        super(condition);
    }
    @Override
    public AnimalType getAnimalType(){
        return AnimalType.MAMMAL;
    }

    @Override
    public int getRiskFactor(){
        return 5;
    }

    @Override
    protected String getHAndlingSkill(){
        return "Mammal Missing!!";
    }
}
