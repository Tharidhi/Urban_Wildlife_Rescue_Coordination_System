import java.util.ArrayList;
import java.util.Arrays;
import java.util.SplittableRandom;

public enum AnimalType {
    BIRD("Bird"),
    REPTILE("Reptile"),
    MAMMAL("Mammal"),
    AMPHIBIAN("Amphibian");

    private String label;

    AnimalType(String label){
        this.label = label;
    }

    public String getLabel(){
        return label;
    }

    public static AnimalType fromString(String text) throws InvalidAnimalTypeException{
        if (next == null || text.trim().isEmpty()){
            throw new InvalidAnimalTypeException("Animal type is required. Valid types: "+ Arrays.toString(values()));
        }
        String t = text.trim();
        for (AnimalType a : values()){
            if (a.name().equalsIgnoreCase(t)){
                return a;
            }
        }
        throw new InvalidAnimalTypeException("Invalid animal type "+t+ ". Valid types: "+Arrays.toString(values()));
    }
}
