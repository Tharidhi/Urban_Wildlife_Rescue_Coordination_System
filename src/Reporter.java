public class Reporter extends Person{

    public Reporter(String id, String name, String phone, String email){
        super(generateID( name, phone, email)name, phone, email);
    }
 private static String generateID(String name, String phone, String email){
        String key = (name == null? "" : name.trim().toLowerCase())+ "|" + (phone == null? "" : phone.trim())+"|" + (email == null? "" :email.trim().toLowerCase());
        return "REP-" +String.format("%08x", key.hashCode());
    }
    @Override
    public String getRole(){
        return "Reporter";
    }
}
