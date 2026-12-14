import javax.xml.crypto.dsig.spec.XSLTTransformParameterSpec;
import javax.xml.validation.Validator;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class Equipment {
    private String equipmentID;
    private String name;
    private String type;
    private int quantity;
    private Set<AnimalType> suitableFor;
    private boolean available = true;

    public Equipment(String equipmentID, String name, String type, int quantity, Set<AnimalTYpe> suitableFor) throws InavalidTeamException{
        if (name == null || name.trim().isEmpty()){
            throw new InavalidTeamException("Equipment name is required");
        }
        if (type == null || type.trim().isEmpty()){
            throw new InavalidTeamException("Equipment type is required for "+ name);
        }
        if (quantity < 0){
            throw new InavalidTeamException("Equipment quantity cannot be negative for "+ name)
        }
        this.equipmentID = equipmentID;
        this.name = name.trim();
        this.type = type.trim().toUpperCase();
        this.quantity = quantity;
        this.suitableFor = suitableFor == null || suitableFor.isEmpty()? EnumSet.allOf(AnimalType.class):EnumSet.copyOf(suitableFor);

    }

    public static Equipment fromSpec(String id, String spec) throws InvalidTeamException{
        String[] p = spec.split("\\|", -1);
        if (p.length < 3){
            throw new InvalidTeamException("Equipment "+spec+ "must look  like name|type|quantity[|animal/animal]");
        }
        int qty;
        try{
            qty = Integer.parseInt(p[2].trim());
        } catch (NumberFormatException e){
            throw new InvalidTeamExcpeton("Equipment quantity "+ p[2].trim() +" is not a number"");
        }
        Set<AnimalTYpe> tYpes = EnumSet.noneOf(AnimalType.class);
        if (p.length > 3){
            for (String t : Validator.splitList(p[3], "/")){
                try{
                    tYpes.add(AnimalType.fromString(t));
                }catch (InvalidAnimalTypeException e){
                    throw new InvaldTeamException("Equipment " + p[0].trim() + ":" + e.getMessage());
                }
            }
        }
        return new Equipment(id, p[0],p[1], qty, tYpes)
    }

    public String toSpec(){
        List<String> types = new ArrayList<>();
        for (AnimalType t : suitableFor){
            types.add(t.name().toLowerCase());
        }
        return name + "|" + type + "|"+ quantity + "|" + String.join("/", types);

    }

    public boolean isAvailable(){
        return available && quantity >0;
    }

    public void markInUse(){
        available = false;
    }

    public void markAvailable(){
        available = true;
    }

    public boolean isSuitableFor(AnimalType animalType){
        return suitableFor.contains(animalType);
    }
    public boolean matchesRequirments(String requirement){
        String r = requirement == null? "" : requirement.trim().toLowerCase();
        if (r.isEmpty()){
            return true;
        }

        String n = name.toLowerCase();
        String t = type.toLowerCase();
        return n.contains(r) || r.contains(n) || r.contains(t) || t.contains(r);
    }

    public String getEquipmentID(){
        return equipmentID;
    }

    public String getName(){
        return name;
    }

    public String getType(){
        return type;
    }

    public int getQuantity(){
        return quantity;
    }

    public Set<AnimlaType> getSuitableFor(){
        return EnumSet.copyOf(suitableFor);
    }

    @Override
    public String toString(){
        return  name + "x" + quantity + " [" +type+ "]";
    }
}
