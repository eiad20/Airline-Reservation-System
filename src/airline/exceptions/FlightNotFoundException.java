package airline.exceptions;

public class FlightNotFoundException extends AirlineException {
    private final String flightId;

    public FlightNotFoundException(String flightId) {
        super("Flight not found: " + flightId);
        this.flightId = flightId;
    }

    public FlightNotFoundException(String flightId, String message) {
        super(message);
        this.flightId = flightId;
    }

    public String getFlightId() {
        return flightId;
    }
}