package airline.exceptions;

public class SeatNotAvailableException extends AirlineException {
    private final String seatNumber;
    public SeatNotAvailableException(String seatNumber)
    {
        super("Seat " + seatNumber + " is not available or does not exist.");
        this.seatNumber = seatNumber;
    }
    public SeatNotAvailableException(String seatNumber, String msg)
    {
        super(msg);
        this.seatNumber = seatNumber;
    }

    public String getSeatNumber() {
        return seatNumber;
    }
}
