import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;


public class RescueTeam {
    private static  Pattern ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");

    private  String teamID;
    private  String teamName;
    private  List<String> members;
    private  Set<AnimalType> animalCategories;
    private  List<String> rescueSkills;
    private  List<Equipment> equipment;
    private  int maxSimultaneousIncidents;
    private  Set<String> activeIncidentIds = new LinkedHashSet<>();
    private TeamStatus status;

    public RescueTeam(String teamID, String teamName, List<String> members, Collection<AnimalType> animalCategories,
                      List<String> rescueSkills, List<Equipment> equipment, TeamStatus status,
                      int maxSimultaneousIncidents) throws InvalidTeamException {
        if (teamID == null || !ID_PATTERN.matcher(teamID.trim()).matches()) {
            throw new InvalidTeamException("Invalid team ID '" + teamID + "' (use letters, digits, - or _).");
        }
        if (members == null || members.isEmpty()) {
            throw new InvalidTeamException("Team " + teamID + " must have at least one member.");
        }
        if (animalCategories == null || animalCategories.isEmpty()) {
            throw new InvalidTeamException("Team " + teamID + " must handle at least one animal category.");
        }
        if (maxSimultaneousIncidents < 1) {
            throw new InvalidTeamException("Team " + teamID + ": maximum simultaneous incidents must be at least 1.");
        }
        if (status == null) {
            throw new InvalidTeamException("Team " + teamID + " needs a status.");
        }
        this.teamID = teamID.trim();
        this.teamName = teamName == null || teamName.trim().isEmpty() ? this.teamID : teamName.trim();
        this.members = new ArrayList<>(members);
        this.animalCategories = EnumSet.copyOf(animalCategories);
        this.rescueSkills = new ArrayList<>();
        if (rescueSkills != null) {
            for (String s : rescueSkills) {
                this.rescueSkills.add(s.trim().toLowerCase());
            }
        }
        this.equipment = equipment == null ? new ArrayList<>() : new ArrayList<>(equipment);
        this.maxSimultaneousIncidents = maxSimultaneousIncidents;
        this.status = status == TeamStatus.UNAVAILABLE ? TeamStatus.UNAVAILABLE : TeamStatus.AVAILABLE;
    }

    public synchronized boolean isAvailable() {
        return status != TeamStatus.UNAVAILABLE && activeIncidentIds.size() < maxSimultaneousIncidents;
    }

    public boolean canHandle(AnimalType type) {
        return animalCategories.contains(type);
    }

    public List<String> findMissingSkills(List<String> required) {
        List<String> missing = new ArrayList<>();
        for (String r : required) {
            if (!rescueSkills.contains(r.trim().toLowerCase())) {
                missing.add(r);
            }
        }
        return missing;
    }

    public List<String> findMissingEquipment(List<String> requirements, AnimalType type) {
        List<String> missing = new ArrayList<>();
        for (String req : requirements) {
            boolean found = false;
            for (Equipment e : equipment) {
                if (e.isAvailable() && e.isSuitableFor(type) && e.matchesRequirement(req)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                missing.add(req);
            }
        }
        return missing;
    }

    public synchronized void assignIncident(String incidentId) throws TeamUnavailableException {
        if (!isAvailable()) {
            throw new TeamUnavailableException("Team " + teamID + " cannot take another incident ("
                    + (status == TeamStatus.UNAVAILABLE ? "unavailable" : "workload " + activeIncidentIds.size()
                                                                          + "/" + maxSimultaneousIncidents) + ").");
        }
        activeIncidentIds.add(incidentId);
        refreshStatus();
    }

    public synchronized void releaseIncident(String incidentId) {
        activeIncidentIds.remove(incidentId);
        refreshStatus();
    }

    /** Sets the status manually: only AVAILABLE and UNAVAILABLE can be requested. */
    public synchronized void setStatus(TeamStatus newStatus) throws InvalidTeamException {
        if (newStatus == TeamStatus.ASSIGNED) {
            throw new InvalidTeamException("ASSIGNED is set automatically when the team has active incidents.");
        }
        this.status = newStatus;
        refreshStatus();
    }

    private void refreshStatus() {
        if (status != TeamStatus.UNAVAILABLE) {
            status = activeIncidentIds.isEmpty() ? TeamStatus.AVAILABLE : TeamStatus.ASSIGNED;
        }
    }

    public String getTeamId() {
        return teamID;
    }

    public String getTeamName() {
        return teamName;
    }

    public List<String> getMembers() {
        return Collections.unmodifiableList(members);
    }

    public Set<AnimalType> getAnimalCategories() {
        return Collections.unmodifiableSet(animalCategories);
    }

    public List<String> getRescueSkills() {
        return Collections.unmodifiableList(rescueSkills);
    }

    public List<Equipment> getEquipment() {
        return Collections.unmodifiableList(equipment);
    }

    public synchronized TeamStatus getStatus() {
        return status;
    }

    public int getMaxSimultaneousIncidents() {
        return maxSimultaneousIncidents;
    }

    public synchronized int getCurrentIncidents() {
        return activeIncidentIds.size();
    }

    public synchronized Set<String> getActiveIncidentIds() {
        return new LinkedHashSet<>(activeIncidentIds);
    }

    @Override
    public String toString() {
        return teamID + " - " + teamName + " [" + getStatus().getLabel() + ", workload "
                + getCurrentIncidents() + "/" + maxSimultaneousIncidents + "]";
    }
}