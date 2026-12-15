public class FileOperationException extends RescueException{

    private static long serialVersionUID = 1l;

    public FileOperationException(String message){
        super(message);
    }
    public FileOperationException(String message, Throwable cause){
        super(message, cause);
    }

}
