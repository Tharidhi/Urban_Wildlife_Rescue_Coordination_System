import java.util.List;

public class RescueCoordinator extends Person{
    private final IncidentManager manager;

    public RescueCoordinator(String id, String name, String phone, String email, IncidentManager manager){
        super(id,name,phone,email);
        this.manager = manager;
    }
@Override
    public String getRole(){
        return "Rescue Coordinator";
    }
    public void registerTeam(RescueTeam team) throws RescueException{
        manager.registerTeam(team);
    }

    public RescueIncident assessPriority(String incidentID) throws RescueException{
        return manager.assessPriority(incidentID);
    }

    public List<MatchEvaluation> searchTeams(String incidentID) throws RescueException{
        return manager.searchSuitableTeams(incidentID);
    }

    public RescueIncident assignTeam(String incidentID, String teamID)throws RescueException{
        return manager.assignTeam(incidentID, teamID);
    }

    public RescueIncident updateStatus(String incidentID, String status)throws RescueException{
        return manager.updateStatus(incidentID,status);
    }

    public List<String> processPendingQueue() throws RescueException{
        return manager.autoAssignPending();
    }

    public String generateReport() throws RescueException{
        return manager.generateReport();
    }
}
