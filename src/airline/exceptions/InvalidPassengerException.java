package airline.exceptions;

public class InvalidPassengerException extends AirlineException {
    private final String passengerId;
    public InvalidPassengerException(String passengerId) {
        super("Passenger not found: " + passengerId);
        this.passengerId = passengerId;
    }
    public InvalidPassengerException(String passengerId, String msg){
        super(msg);
        this.passengerId = passengerId;
    }

    public String getPassengerId() {
        return passengerId;
    }
}
