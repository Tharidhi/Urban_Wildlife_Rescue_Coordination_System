public class InvalidTeamException extends RescueException{

        private static long serialVersionUID = 1l;

        public InvalidTeamException(String message){
            super(message);
        }
        public InvalidTeamException(String message, Throwable cause){
            super(message, cause);
        }


}
