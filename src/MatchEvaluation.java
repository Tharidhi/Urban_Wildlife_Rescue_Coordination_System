import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

public class MatchEvaluation {
    private RescueTeam team;
    private List<String> problems = new ArrayList<>();
    private int score;

    public MatchEvaluation(RescueTeam team){
        this.team = team;
    }
    void addProblems(String problem){
        problems.add(problem);
    }
    void setScore(int score){
        this.score = score;
    }
    public RescueTeam getTeam(){
        return team;
    }
    public int getScore(){
        return score;
    }
    public boolean isSuitable(){
        return problems.isEmpty();
    }
    public List<String> getProblems(){
        return Collections.unmodifiableList(problems);
    }
}
