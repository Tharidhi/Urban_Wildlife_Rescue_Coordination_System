import java.util.List;
import java.util.ArrayList;
import java.util.Objects;

public abstract class Animal {
    private final AnimalCondition condition;

    protected Animal(AnimalCondition condition){
        this.condition = Objects.requireNonNull(condition,"Animal Condition");
    }

    public abstract AnimalType getAnimalType();
    public abstract int getRiskFactor();
    protected abstract String getHandlingSkill();

    public AnimalCondition getCondition() {
        return condition;
    }

    public  List<String> getRequiredSkills(){
        List<String> skills = new ArrayList<>();
        if (condition.getExtraSkill() != null){
            skills.add(condition.getExtraSkill());
        }
        return skills;
    }

    public String describe(){
        return getAnimalType().getLabel() + "( "+ condition.name().toLowerCase() + " )";
    }

    @Override
    public String toString(){
        return describe();
    }
}
