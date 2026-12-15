public class InvalidPriorityException extends RescueException{
    private static long serialVersionUID = 1L;

    public InvalidPriorityException(String message){
        super(message);
    }
    public InvalidPriorityException(String message, Throwable cause){
        super(message, cause);
    }
}
