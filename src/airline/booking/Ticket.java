package airline.booking;

import airline.exceptions.InvalidInputException;
import java.util.Locale;
import java.util.Objects;

/**
 * Boarding pass / ticket rebuilt deterministically from a {@code CONFIRMED} {@link Booking}.
 * Tickets are never persisted directly (Shared Contract v2.1).
 */
public class Ticket {
    private static final int TICKET_ID_OFFSET = 2000;
    private static final String TICKET_PREFIX = "TK-";

    private final String ticketId;
    private final Booking booking;

    /**
     * Constructs a ticket linked to the given booking.
     */
    public Ticket(String ticketId, Booking booking) {
        if (ticketId == null || ticketId.isBlank()) {
            throw new InvalidInputException("Ticket ID cannot be blank.");
        }
        if (booking == null) {
            throw new InvalidInputException("Booking cannot be null.");
        }
        this.ticketId = ticketId.trim();
        this.booking = booking;
    }

    /**
     * Derives a deterministic ticket ID from a booking ID (e.g., {@code BK-4001 -> TK-6001}).
     */
    public static String deriveTicketId(String bookingId) {
        if (bookingId == null || bookingId.isBlank()) {
            throw new InvalidInputException("Booking ID cannot be blank.");
        }
        String normalized = bookingId.trim().toUpperCase(Locale.ROOT);
        int dash = normalized.lastIndexOf('-');
        if (dash >= 0 && dash < normalized.length() - 1) {
            String suffix = normalized.substring(dash + 1);
            try {
                int numericPart = Integer.parseInt(suffix);
                return TICKET_PREFIX + (numericPart + TICKET_ID_OFFSET);
            } catch (NumberFormatException ignored) {
                // Fall back to deterministic prefixing for non-numeric custom booking IDs.
            }
        }
        return TICKET_PREFIX + normalized;
    }

    /**
     * Returns the deterministic ticket identifier.
     */
    public String getTicketId() {
        return ticketId;
    }

    /**
     * Returns the confirmed booking represented by this ticket.
     */
    public Booking getBooking() {
        return booking;
    }

    /**
     * Prints a formatted summary of this ticket to standard output.
     */
    public void displayInfo() {
        System.out.println(this);
    }

    @Override
    public String toString() {
        return String.format(
                Locale.ROOT,
                "Ticket %s [Booking %s | %s | %s %s->%s | Seat %s]",
                ticketId,
                booking.getBookingId(),
                booking.getPassenger().getName(),
                booking.getFlight().getFlightId(),
                booking.getFlight().getOrigin(),
                booking.getFlight().getDestination(),
                booking.getSeat().getSeatNumber());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Ticket other)) {
            return false;
        }
        return Objects.equals(ticketId, other.ticketId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ticketId);
    }
}
