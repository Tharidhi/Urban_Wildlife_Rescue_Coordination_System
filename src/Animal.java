import java.util.List;
import java.util.ArrayList;
import java.util.Objects;

public abstract class Animal {
    private final animalCondition condition;

    protected Animal(animalCondition condition){
        this.condition = Objects.requireNonNull(condition,"Animal Condition");
    }

    public abstract AnimalType getAnimalType();
    public abstract int getRiskFActor();
    public abstract String getHandlingSkill();

    public animalCondition getCondition() {
        return condition;
    }

    public  List<String> getRequiredSkills(){
        List<String> skills = new ArrayList<>();
        skills.add(getHandlingSkill() != null){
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
