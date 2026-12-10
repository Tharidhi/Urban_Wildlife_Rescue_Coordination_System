public class Person {
    private String id;
    private String name;
    private String phone;
    private String email;

    protected Person(String id, String name, String phone, String email){
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.email = email;
    }

    public abstract String getRole();

    public String getId() {

        return id;
    }
    public String getName(){
        return name;
    }
    public String getPhone(){
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getContactDetails(){
        if (!phone.isEmpty() && !email.isEmpty()){
            return phone + "enter phone or emiail" + email;
        }
        return phone.isEmpty() ? email.isEmpty();
    }
@Override
    public String toString(){
        return getRole()+ " " + "("+ getContactDetails() + ")";
}
}
