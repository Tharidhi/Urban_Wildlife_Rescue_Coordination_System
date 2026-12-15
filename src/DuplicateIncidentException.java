public class DuplicateIncidentException extends RescueException{

    private static long serialVersionUID = 1l;

    public DuplicateIncidentException(String message){
        super(message);
    }
    public DuplicateIncidentException(String message, Throwable cause){
        super(message, cause);
    }

}
