package airline.exceptions;

public class BookingNotFoundException extends AirlineException {
    private final String bookingId;
    public BookingNotFoundException(String bookingId) {
      super("Booking not found or not confirmed: " + bookingId);
      this.bookingId = bookingId;
    }
    public BookingNotFoundException(String bookingId, String msg){
      super(msg);
      this.bookingId = bookingId;
    }

  public String getBookingId() {
    return bookingId;
  }
}
