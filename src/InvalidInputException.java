public class InvalidInputException extends RescueException{

    private static long serialVersionUID = 1l;

    public InvalidInputException(String message){
        super(message);
    }
    public InvalidInputException(String message, Throwable cause){
        super(message, cause);
    }

}
