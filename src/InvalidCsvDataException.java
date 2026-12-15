public class InvalidCsvDataException extends RescueException{

    private static long serialVersionUID = 1l;

    public InvalidCsvDataException(String message){
        super(message);
    }
    public InvalidCsvDataException(String message, Throwable cause){
        super(message, cause);
    }

}
