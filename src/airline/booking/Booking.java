package airline.booking;

import airline.exceptions.InvalidInputException;
import airline.flights.Flight;
import airline.users.Passenger;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

/**
 * Represents a passenger's reservation linking a {@link Passenger}, {@link Flight}, and {@link Seat}.
 */
public class Booking {
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final String bookingId;
    private final Passenger passenger;
    private final Flight flight;
    private Seat seat;
    private BookingStatus status;
    private final LocalDateTime createdAt;
    private String paymentId;

    /**
     * Constructs a booking with no payment ID attached yet (Shared Contract v2.1 6-arg constructor).
     */
    public Booking(
            String bookingId,
            Passenger passenger,
            Flight flight,
            Seat seat,
            BookingStatus status,
            LocalDateTime createdAt) {
        this(bookingId, passenger, flight, seat, status, createdAt, null);
    }

    /**
     * Full-args constructor including an optional payment identifier.
     */
    public Booking(
            String bookingId,
            Passenger passenger,
            Flight flight,
            Seat seat,
            BookingStatus status,
            LocalDateTime createdAt,
            String paymentId) {
        if (bookingId == null || bookingId.isBlank()) {
            throw new InvalidInputException("Booking ID cannot be blank.");
        }
        if (passenger == null) {
            throw new InvalidInputException("Passenger cannot be null.");
        }
        if (flight == null) {
            throw new InvalidInputException("Flight cannot be null.");
        }
        if (seat == null) {
            throw new InvalidInputException("Seat cannot be null.");
        }
        if (status == null) {
            throw new InvalidInputException("Booking status cannot be null.");
        }
        if (createdAt == null) {
            throw new InvalidInputException("Booking creation timestamp cannot be null.");
        }
        this.bookingId = bookingId.trim();
        this.passenger = passenger;
        this.flight = flight;
        this.seat = seat;
        this.status = status;
        this.createdAt = createdAt;
        this.paymentId = (paymentId == null || paymentId.isBlank()) ? null : paymentId.trim();
    }

    /**
     * Returns the unique booking identifier (e.g., {@code "BK-4001"}).
     */
    public String getBookingId() {
        return bookingId;
    }

    /**
     * Returns the passenger who holds this booking.
     */
    public Passenger getPassenger() {
        return passenger;
    }

    /**
     * Returns the flight reserved by this booking.
     */
    public Flight getFlight() {
        return flight;
    }

    /**
     * Returns the seat assigned to this booking (shared instance from {@link SeatMap}).
     */
    public Seat getSeat() {
        return seat;
    }

    /**
     * Returns the current booking status.
     */
    public BookingStatus getStatus() {
        return status;
    }

    /**
     * Returns the timestamp when this booking was created.
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns the payment ID linked upon confirmation, or {@code null} if unpaid.
     */
    public String getPaymentId() {
        return paymentId;
    }

    void setSeat(Seat seat) {
        if (seat == null) {
            throw new InvalidInputException("Seat cannot be null.");
        }
        this.seat = seat;
    }

    void setStatus(BookingStatus status) {
        if (status == null) {
            throw new InvalidInputException("Booking status cannot be null.");
        }
        this.status = status;
    }

    void setPaymentId(String paymentId) {
        this.paymentId = (paymentId == null || paymentId.isBlank()) ? null : paymentId.trim();
    }

    /**
     * Prints a formatted summary of this booking to standard output.
     */
    public void displayInfo() {
        System.out.println(this);
    }

    @Override
    public String toString() {
        return String.format(
                Locale.ROOT,
                "Booking %s [%s] | %s | %s (%s -> %s) | Seat %s (%s) | Created: %s",
                bookingId,
                status,
                passenger.getName(),
                flight.getFlightId(),
                flight.getOrigin(),
                flight.getDestination(),
                seat.getSeatNumber(),
                seat.getSeatClass(),
                createdAt.format(DISPLAY_FMT));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Booking other)) {
            return false;
        }
        return Objects.equals(bookingId, other.bookingId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(bookingId);
    }
}
