package airline.booking;

import airline.exceptions.InvalidInputException;
import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.DomesticFlight;
import airline.flights.Flight;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BookingAndTicketTest {

    private static final LocalDateTime DEP = LocalDateTime.of(2027, 6, 15, 14, 0);
    private static final LocalDateTime ARR = LocalDateTime.of(2027, 6, 15, 16, 30);

    private static Flight sampleFlight() {
        return new DomesticFlight(
                "FL-1001", "CAI", "SSH", DEP, ARR, 250.0,
                new Aircraft("Airbus A320", 180, 6),
                new Airline("EgyptAir", "MS"));
    }

    private static Passenger samplePassenger() {
        return new RegularPassenger(
                "PS-2001", "Ziad Ahmed", "ziad@airline.com", "+201012345678",
                Person.hashPassword("pass123"), "EG123456", "Egyptian", 500.0);
    }

    @Test
    void booking_equalityIsByIdAndSupportsOptionalPaymentId() {
        Passenger p = samplePassenger();
        Flight f = sampleFlight();
        Seat s = new EconomySeat("10A");

        Booking b1 = new Booking("BK-4001", p, f, s, BookingStatus.PENDING, DEP.minusDays(5));
        Booking b2 = new Booking("BK-4001", p, f, new BusinessSeat("4A"), BookingStatus.CONFIRMED, DEP.minusDays(2), "PM-5001");
        Booking b3 = new Booking("BK-4002", p, f, s, BookingStatus.PENDING, DEP.minusDays(5));

        assertEquals(b1, b2);
        assertEquals(b1.hashCode(), b2.hashCode());
        assertNotEquals(b1, b3);
        assertNull(b1.getPaymentId());
        assertEquals("PM-5001", b2.getPaymentId());

        assertThrows(InvalidInputException.class,
                () -> new Booking(" ", p, f, s, BookingStatus.PENDING, DEP));
        assertThrows(InvalidInputException.class,
                () -> new Booking("BK-4003", null, f, s, BookingStatus.PENDING, DEP));
    }

    @Test
    void ticket_derivesDeterministicIdFromBookingId() {
        assertEquals("TK-6001", Ticket.deriveTicketId("BK-4001"));
        assertEquals("TK-6042", Ticket.deriveTicketId("bk-4042"));
        assertEquals("TK-CUSTOM", Ticket.deriveTicketId("custom"));

        Booking b = new Booking("BK-4001", samplePassenger(), sampleFlight(),
                new FirstClassSeat("1A"), BookingStatus.CONFIRMED, DEP.minusDays(1));
        Ticket t1 = new Ticket(Ticket.deriveTicketId(b.getBookingId()), b);
        Ticket t2 = new Ticket("TK-6001", b);

        assertEquals(t1, t2);
        assertEquals(t1.hashCode(), t2.hashCode());
        assertTrue(t1.toString().contains("TK-6001"));
        assertTrue(t1.toString().contains("BK-4001"));
    }
}
