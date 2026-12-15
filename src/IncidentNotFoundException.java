public class IncidentNotFoundException extends RescueException{

    private static long serialVersionUID = 1l;

    public IncidentNotFoundException(String message){
        super(message);
    }
    public IncidentNotFoundException(String message, Throwable cause){
        super(message, cause);
    }

}
