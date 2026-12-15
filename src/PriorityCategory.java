import java.util.Arrays;
import java.util.SplittableRandom;

public enum PriorityCategory {
    CRITICAL("Critical",75),
    HIGH("High",55),
    MEDIUM("Medium",35),
    LOW("Low",0);

    private String label;
    private int minScore;

    PriorityCategory(String label, int minScore){
        this.label = label;
        this.minScore = minScore;
    }

    public String getLabel(){
        return label;
    }
    public int getMinScore(){
        return minScore;
    }

    public static PriorityCategory fromScore(int score) throws InvaliPriorityException{
        if (score <0 || score >100){
            throw new InvaliPriorityException("Priority score must be between 0 and 100 (got: "+score+")");
        }
        for (PriorityCategory c : values()){
            if (score >= c.minScore){
                return c;
            }
        }
        return LOW;
    }
    public static PriorityCategory fromString(String text) throws InvaliPriorityException{
        if (text == null || text.trim().isEmpty()){
            throw new InvaliPriorityException("Priority category is required. Valid values: "+ Arrays.toString(values()));
        }
        for (PriorityCategory c : values()){
            if (c.name().equalsIgnoreCase(text.trim())){
                return c;
            }
        }
        throw new InvaliPriorityException("Invalid priority category " +text.trim()+ ". Valid values: "+Arrays.toString(values()));
    }
}
