import java.util.Arrays;

public enum IncidentStatus {
    PENDING ("Pending"),
    ASSIGNED("Assigned"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    private String label;

    IncidentStatus(String label){
        this.label = label;
    }

    public String getLabel(){
        return label;
    }
    public static IncidentStatus fromString(String text) throws InvalidInputException {
        if (text == null || text.trim().isEmpty()) {
            throw new InvalidInputException("Incident status is required. Valid values: " + Arrays.toString(values()));
        }
        String t = text.trim().toUpperCase().replace(' ', '_').replace('-', '_');
        for (IncidentStatus s : values()) {
            if (s.name().equals(t)) {
                return s;
            }
        }
        throw new InvalidInputException("Invalid incident status '" + text.trim() + "'. Valid values: " + Arrays.toString(values()));
    }
}
