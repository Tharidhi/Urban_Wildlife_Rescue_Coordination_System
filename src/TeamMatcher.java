import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;


public class TeamMatcher {

    public MatchEvaluation evaluate(RescueTeam team, RescueIncident incident) {
        MatchEvaluation result = new MatchEvaluation(team);
        AnimalType type = incident.getAnimal().getAnimalType();

        if (team.getStatus() == TeamStatus.UNAVAILABLE) {
            result.addProblem("team is unavailable");
        } else if (!team.isAvailable()) {
            result.addProblem("at maximum workload (" + team.getCurrentIncidents() + "/" + team.getMaxSimultaneousIncidents() + ")");
        }
        if (!team.canHandle(type)) {
            result.addProblem("does not handle " + type.getLabel().toLowerCase() + "s");
        }
        List<String> missingSkills = team.findMissingSkills(incident.getAnimal().getRequiredSkills());
        if (!missingSkills.isEmpty()) {
            result.addProblem("missing skills: " + String.join(", ", missingSkills));
        }
        List<String> missingEquipment = team.findMissingEquipment(incident.getSpecialRequirements(), type);
        if (!missingEquipment.isEmpty()) {
            result.addProblem("missing equipment: " + String.join(", ", missingEquipment));
        }
        if (result.isSuitable()) {
            result.setScore(score(team, incident));
        }
        return result;
    }

    private int score(RescueTeam team, RescueIncident incident) {
        double freeCapacity = 1.0 - (double) team.getCurrentIncidents() / team.getMaxSimultaneousIncidents();
        int score = 40 + (int) Math.round(freeCapacity * 30);
        if (team.getAnimalCategories().size() == 1) {
            score += 15;
        }
        int extraSkills = team.getRescueSkills().size() - incident.getAnimal().getRequiredSkills().size();
        score += Math.max(0, Math.min(extraSkills, 3)) * 5;
        return Math.min(score, 100);
    }

    public List<MatchEvaluation> evaluateAll(RescueIncident incident, Collection<RescueTeam> teams) {
        List<MatchEvaluation> all = new ArrayList<>();
        for (RescueTeam t : teams) {
            all.add(evaluate(t, incident));
        }
        all.sort(Comparator.comparing((MatchEvaluation m) -> !m.isSuitable())
                .thenComparing(Comparator.comparingInt(MatchEvaluation::getScore).reversed())
                .thenComparing(m -> m.getTeam().getTeamID()));
        return all;
    }

    /** Suitable teams only, best match first. */
    public List<MatchEvaluation> findSuitableTeams(RescueIncident incident, Collection<RescueTeam> teams) {
        List<MatchEvaluation> suitable = new ArrayList<>();
        for (MatchEvaluation m : evaluateAll(incident, teams)) {
            if (m.isSuitable()) {
                suitable.add(m);
            }
        }
        return suitable;
    }

    /** Throws a specific exception explaining why the team cannot be assigned to the incident. */
    public void verifyAssignable(RescueTeam team, RescueIncident incident) throws RescueException {
        AnimalType type = incident.getAnimal().getAnimalType();
        if (team.getStatus() == TeamStatus.UNAVAILABLE) {
            throw new TeamUnavailableException("Team " + team.getTeamID() + " is currently unavailable.");
        }
        if (!team.isAvailable()) {
            throw new TeamUnavailableException("Team " + team.getTeamID() + " is at maximum workload ("
                    + team.getCurrentIncidents() + "/" + team.getMaxSimultaneousIncidents() + ").");
        }
        if (!team.canHandle(type)) {
            throw new InvalidTeamException("Team " + team.getTeamID() + " does not handle " + type.getLabel().toLowerCase() + "s.");
        }
        List<String> missingSkills = team.findMissingSkills(incident.getAnimal().getRequiredSkills());
        if (!missingSkills.isEmpty()) {
            throw new InvalidTeamException("Team " + team.getTeamID() + " lacks required skills: " + String.join(", ", missingSkills) + ".");
        }
        List<String> missingEquipment = team.findMissingEquipment(incident.getSpecialRequirements(), type);
        if (!missingEquipment.isEmpty()) {
            throw new MissingEquipmentException("Team " + team.getTeamID() + " does not have the required equipment: "
                    + String.join(", ", missingEquipment) + ".");
        }
    }
}