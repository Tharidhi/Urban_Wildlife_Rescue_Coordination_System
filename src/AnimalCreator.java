public class AnimalCreator {
    private AnimalCreator(){
    }

    public static Animal create(String type, AnimalCondition condition)throws InvalidAnimalTYpeEception{
        return create(AnimalType.formString(type), condition);
    }

    public static Animal create(AnimalType type, AnimalCondition condition){
        switch (type){
            case BIRD:
                return new Bird(condition);
            case REPTILE:
                return new Reptile(condition);
            case MAMMAL:
                return new Mammal(condition);
            case AMPHIBIAN:
                return new Amphibian(condition);
            default:
                throw new IllegalArgumentException("Unsupported animal type "+ type);

        }
    }
}
