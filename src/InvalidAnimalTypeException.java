public class InvalidAnimalTypeException extends RescueException{
    private static long serialVersionUID = 1L;

    public InvalidAnimalTypeException(String message){
        super(message);
    }

    public InvalidAnimalTypeException(String message,Throwable cause){
        super(message, cause);
    }
}
