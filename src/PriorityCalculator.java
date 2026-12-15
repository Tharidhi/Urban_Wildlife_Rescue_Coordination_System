

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PriorityCalculator {
    private static int DANGER_POINTS = 30;
    private static int POINTS_PER_ANIMAL = 2;
    private static int MAX_COUNTED_ANIMALS = 10;
    private static Map<String, Integer> LOCATION_RISK= new LinkedHashMap<>();

    static {
        LOCATION_RISK.put("highway",10);
        LOCATION_RISK.put("motorway",10);
        LOCATION_RISK.put("road",10);
        LOCATION_RISK.put("railway",10);
        LOCATION_RISK.put("drain",9);
        LOCATION_RISK.put("canal",9);
        LOCATION_RISK.put("river",9);
        LOCATION_RISK.put("lake",9);
        LOCATION_RISK.put("pond",9);
    }

    public int calculateScore(RescueIncident incident) throws InvalidPriorityException {
        if (incident == null) {
            throw new InvalidPriorityException("Cannot calculate priority: incident is missing!!");
        }
        if (incident.getNumberOfAnimals() < 1) {
            throw new InvalidPriorityException("Cannot calculate priority: number os animals must be at least 1.");
        }
        if (incident.getLocation() == null || incident.getLocation().trim().isEmpty()) {
            throw new InvalidPriorityException("Cannot calculate priority: location is missing!!");
        }
        int score = incident.getAnimal().getCondition().getWeight();
        if (incident.isImmediateDanger()) {
            score += DANGER_POINTS;
        }
        score += Math.min(incident.getNumberOfAnimals(), MAX_COUNTED_ANIMALS) * POINTS_PER_ANIMAL;
        score += locationRisk(incident.getLocation());
        score += incident.getAnimal().getRiskFactor();
        return Math.min(score,100);
    }

    public int locationRisk(String location){
        String l = location.toLowerCase();
        int best = 0;
        for (Map.Entry<String,Integer> e : LOCATION_RISK.entrySet()){
            if (l.contains(e.getKey())) {
                best = Math.max(best, e.getValue());
            }
        }
        return best;
    }
    public PriorityCategory assignCategory (int score) throws InvalidPriorityException{
        return PriorityCategory.fromScore(score);
    }
}
