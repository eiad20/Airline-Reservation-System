package airline.exceptions;

public class AirlineException extends Exception {
    public AirlineException(String message) {
        super(message);
    }

    // added this overload so wrapped exceptions keep their original cause when rethrown
    public AirlineException(String message, Throwable cause) {
        super(message, cause);
    }
}
