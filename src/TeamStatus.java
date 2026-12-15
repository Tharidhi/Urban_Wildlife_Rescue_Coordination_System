import java.util.Arrays;

public enum TeamStatus {
    AVAILABLE("Available"),
    ASSIGNED("Assigned"),
    UNAVAILABLE("Unavailable");

    private String label;

    TeamStatus(String label){
        this.label = label;
    }

    public String getLabel(){
        return label;
    }
    public static TeamStatus fromString(String text) throws InvalidTeamException{
        if (text == null || text.trim().isEmpty()){
            throw new InvalidTeamException("Team status is required. Valid values: "+ Arrays.toString(values()));
        }

        for (TeamStatus s : values()){
            if (s.name().equalsIgnoreCase(text.trim())){
                return s;
            }
        }
        throw new InvalidTeamException("Invalid team status "+text.trim()+ ". Valid values: "+Arrays.toString(values()));
        }
    }

