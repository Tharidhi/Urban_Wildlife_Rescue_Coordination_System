public class IncidentRequest {
    private String reporterName;
    private String reporterPhone;
    private String reporterEmail;
    private String animalType;
    private String condition;
    private String location;
    private int numberOfAnimals;
    private boolean immediateDanger;
    private String specialRequirements;

    public IncidentRequest(String reporterName, String reporterPhone, String reporterEmail, String animalType, String condition, String location, int numberOfAnimals, boolean immediateDanger, String specialRequirements){
        this.reporterName = reporterName;
        this.reporterPhone = reporterPhone;
        this.reporterEmail = reporterEmail;
        this.animalType = animalType;
        this.condition = condition;
        this.location = location;
        this.numberOfAnimals = numberOfAnimals;
        this.immediateDanger = immediateDanger;
        this.specialRequirements = specialRequirements;
    }

    public String getReporterName() {
        return reporterName;
    }

    public String getReporterPhone() {
        return reporterPhone;
    }

    public String getReporterEmail() {
        return reporterEmail;
    }

    public String getAnimalType() {
        return animalType;
    }

    public String getCondition() {
        return conditions;
    }

    public String getLocation() {
        return location;
    }

    public int getNumberOfAnimals() {
        return numberOfAnimals;
    }

    public boolean isImmediateDanger() {
        return immediateDanger;
    }

    public String getSpecialRequirements() {
        return specialRequirements;
    }
}

