public class RescueException extends Exception{
    private static long serialVersionUID = 1L;

    public RescueException(String message){
        super(message);
    }

    private RescueException(String message, Throwable cause){
        super(message, cause);
    }
}
