public class MissingLocationException extends RescueException{
    private static long serialVersionUID = 1l;

    public MissingLocationException(String message){
        super(message);
    }
    public MissingLocationException(String message, Throwable cause){
        super(message, cause);
    }
}
