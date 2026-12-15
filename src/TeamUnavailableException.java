public class TeamUnavailableException extends RescueException {

    private static long serialVersionUID = 1l;

    public TeamUnavailableException(String message){
        super(message);
    }
    public TeamUnavailableException(String message, Throwable cause){
        super(message, cause);
    }

}
