public class AnimalCreator {
    private AnimalCreator(){
    }

    public static Animal create(String type, AnimalCondition condition)throws InvalidAnimalTypeException{
        return create(AnimalType.fromString(type), condition);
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
