package airline.ui;

import airline.ReservationSystem;
import airline.booking.Booking;
import airline.booking.Seat;
import airline.booking.SeatMap;
import airline.booking.Ticket;
import airline.exceptions.AirlineException;
import airline.flights.Flight;
import airline.users.Passenger;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// lets MyBookingsPanel talk to the real booking manager and notify MainFrame to save csv on changes
public class BookingServiceAdapter implements MyBookingsPanel.BookingService {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);
    private static final int MAX_SEAT_CHOICES = 60;

    private final ReservationSystem rs;
    private final Runnable onDataChanged;

    public BookingServiceAdapter(ReservationSystem rs) { this(rs, null); }

    public BookingServiceAdapter(ReservationSystem rs, Runnable onDataChanged) {
        this.rs = rs;
        this.onDataChanged = onDataChanged;
    }

    @Override
    public List<MyBookingsPanel.BookingSummary> getBookingsFor(Passenger passenger) {
        List<MyBookingsPanel.BookingSummary> out = new ArrayList<>();
        if (passenger == null) return out;
        for (Booking b : rs.getBookingManager().getBookingsByPassenger(passenger.getId())) {
            out.add(summary(b));
        }
        out.sort((a, c) -> c.getBookingId().compareTo(a.getBookingId())); // newest first
        return out;
    }

    @Override
    public void cancelBooking(String bookingId) throws AirlineException {
        rs.cancelBooking(bookingId);
        if (onDataChanged != null) onDataChanged.run();
    }

    @Override
    public void changeSeat(String bookingId, String newSeatNumber) throws AirlineException {
        rs.getBookingManager().changeSeat(bookingId, newSeatNumber);
        if (onDataChanged != null) onDataChanged.run();
    }

    @Override
    public MyBookingsPanel.TicketSummary getTicket(String bookingId) throws AirlineException {
        Ticket t = rs.getBookingManager().getTicket(bookingId);   // throws unless CONFIRMED
        Booking b = rs.getBookingManager().findBookingById(bookingId);
        Flight f = b.getFlight();
        return new MyBookingsPanel.TicketSummary(
                t.getTicketId(), b.getBookingId(), b.getPassenger().getName(), f.getFlightId(),
                route(f), f.getDepartureTime().format(WHEN),
                b.getSeat().getSeatNumber(), b.getSeat().getSeatClass(), price(b));
    }

    private MyBookingsPanel.BookingSummary summary(Booking b) {
        Flight f = b.getFlight();
        String lockReason = b.getStatus() == airline.booking.BookingStatus.CANCELLED
                ? null
                : rs.getBookingManager().getModificationRestriction(b, "modify");
        return new MyBookingsPanel.BookingSummary(
                b.getBookingId(), f.getFlightId(), route(f), f.getDepartureTime().format(WHEN),
                b.getSeat().getSeatNumber(), b.getSeat().getSeatClass(),
                b.getStatus().name(), price(b), alternativeSeats(b), lockReason);
    }

    // Free seats in the same cabin, used by the change seat picker.
    private List<String> alternativeSeats(Booking b) {
        List<String> seats = new ArrayList<>();
        try {
            SeatMap map = rs.getBookingManager().getSeatMap(b.getFlight().getFlightId());
            for (Seat s : map.getAvailableSeats()) {
                if (s.getSeatClass().equals(b.getSeat().getSeatClass())) {
                    seats.add(s.getSeatNumber());
                    if (seats.size() >= MAX_SEAT_CHOICES) break;
                }
            }
        } catch (AirlineException ignored) {
            // flight no longer exists
        }
        return seats;
    }

    private double price(Booking b) {
        return rs.getPaymentManager().getPricingService()
                .calculateFinalPrice(b.getFlight(), b.getSeat(), b.getPassenger());
    }

    private static String route(Flight f) { return f.getOrigin() + " \u2192 " + f.getDestination(); }
}
