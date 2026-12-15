public class PriorityConflictException extends RescueException{
    private static long serialVersionUID = 1l;

    public PriorityConflictException(String message){
        super(message);
    }
    public PriorityConflictException(String message, Throwable cause){
        super(message, cause);
    }

}
