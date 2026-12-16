
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class RescueIncident implements Comparable<RescueIncident>{
    private String incidentID;
    private Animal animal;
    private int numberOfAnimals;
    private String location;
    private boolean immediateDanger;
    private List<String> specialRequirements;
    private Reporter reporter;
    private LocalDateTime reportedAt;

    private int priorityScore = -1;
    private PriorityCategory priorityCategory;
    private IncidentStatus status = IncidentStatus.PENDING;
    private RescueTeam assignedTeam;


    public RescueIncident(String incidentID, Animal animal, int numberOfAnimals, String location, boolean immediateDanger, List<String> specialRequirements, Reporter reporter, LocalDateTime reportedAt){
        this.incidentID = Objects.requireNonNull(incidentID,"IncidentID");
        this.animal = Objects.requireNonNull(animal, "Animal");
        this.numberOfAnimals = numberOfAnimals;
        this.location = location;
        this.immediateDanger = immediateDanger;
        this.specialRequirements = specialRequirements == null ? new ArrayList<>(): new ArrayList<>(specialRequirements);
        this.reporter = Objects.requireNonNull(reporter,"Reporter");
        this.reportedAt = reportedAt == null? LocalDateTime.now() : reportedAt;
    }

    public void setPriority(int score) throws InvalidPriorityException{
        PriorityCategory category = PriorityCategory.fromScore(score);
        this.priorityScore = score;
        this.priorityCategory = category;
    }

    public boolean isAssessed(){
        return priorityCategory != null;
    }

    public boolean isPending(){
        return status == IncidentStatus.PENDING;
    }
    public String getIncidentID(){
        return incidentID;
    }

    public Animal getAnimal() {
        return animal;
    }

    public int getNumberOfAnimals() {
        return numberOfAnimals;
    }

    public String getLocation() {
        return location;
    }

    public boolean isImmediateDanger() {
        return immediateDanger;
    }

    public List<String> getSpecialRequirements() {
        return Collections.unmodifiableList(specialRequirements);
    }

    public String getSpecialRequirementsText() {
        return specialRequirements.isEmpty()? " ": String.join("; ",specialRequirements);
    }

    public Reporter getReporter() {
        return reporter;
    }

    public LocalDateTime getReportedAt() {
        return reportedAt;
    }

    public int getPriorityScore() {
        return priorityScore;
    }

    public PriorityCategory getPriorityCategory() {
        return priorityCategory;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public RescueTeam getAssignedTeam() { return assignedTeam; }
    public void setAssignedTeam(RescueTeam team) { this.assignedTeam = team; }
    public void setStatus(IncidentStatus status) { this.status = status; }

    public String getDetails(){
        StringBuilder sb = new StringBuilder();
        sb.append("Incident ID: ").append(incidentID).append('\n');
        sb.append("Reported at: ").append(reportedAt.toString().replace('T',' ')).append('\n');
        sb.append("Animal: ").append(animal.describe()).append("x").append(numberOfAnimals).append('\n');
        sb.append("Location: ").append(location).append('\n');
        sb.append("Immediate danger: ").append(immediateDanger ? "Yes": "No").append('\n');
        sb.append("Special needs: ").append(specialRequirements.isEmpty() ? "None": getSpecialRequirementsText()).append('\n');
        sb.append("Reporter: ").append(reporter.getName()).append("(").append(reporter.getContactDetails()).append('\n');
        sb.append("Priority: ").append(isAssessed() ? priorityCategory.getLabel()+ "(score " +priorityScore+ ")" : "Not assessed").append('\n');
        sb.append("Status: ").append(status.getLabel()).append('\n');
        sb.append("Assigned team: ").append(assignedTeam == null? "-":assignedTeam.getTeamID()+ " "+ assignedTeam.getTeamName());
        return sb.toString();
    }

    @Override
    public int compareTo(RescueIncident other){
        int a = priorityCategory == null? Integer.MAX_VALUE:priorityCategory.ordinal();
        int b = other.priorityCategory == null? Integer.MAX_VALUE: other.priorityCategory.ordinal();
        if (a != b){
            return Integer.compare(a,b);
        }
        int s = Integer.compare(other.priorityScore, priorityScore);
        if (s != 0){
            return s;
        }
        int t= reportedAt.compareTo(other.reportedAt);
        return t != 0? t : incidentID.compareTo(other.incidentID);
    }

    @Override
    public boolean equals(Object o){
        return o instanceof RescueIncident && ((RescueIncident)o).incidentID.equals(incidentID);
    }

    @Override
    public int hashCode(){
        return incidentID.hashCode();
    }

    @Override
    public String toString(){
        return incidentID+ " " + animal.describe()+ " @ " +location+" ["+status.getLabel()+ "]";
    }
}
