public class MissingEquipmentException extends RescueException{

    private static long serialVersionUID = 1l;

    public MissingEquipmentException(String message){
        super(message);
    }
    public MissingEquipmentException(String message, Throwable cause){
        super(message, cause);
    }

}
