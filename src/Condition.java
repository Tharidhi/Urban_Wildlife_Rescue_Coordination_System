import java.util.Arrays;
import java.util.concurrent.Callable;

public enum Condition {
    INJURED(40,"first aid"),
    TRAPPED(30,"technical rescue"),
    ABANDONED(20,null),
    DISPLACED(10,null);

    private int weight;
    private String extraSkill;

    Condition(int weight, String extraSkill){
        this.weight = weight;
        this.extraSkill = extraSkill;
    }
    public int getWeight(){
        return weight;
    }
    public String getExtraSkill(){
        return extraSkill;
    }

    public static Condition fromString(String text) throws InvalidInputException {
        if (text == null || text.trim().isEmpty()) {
            throw new InvalidInputException("Animal condition is required. Valid values: " + Arrays.toString(values()));
        }
        for (Condition c : values()) {
            if (c.name().equalsIgnoreCase(text.trim())) {
                return c;
            }
        }
        throw new InvalidInputException("Invalid condition " + text.trim() + ". Valid values: " + Arrays.toString(values()));
    }
}
