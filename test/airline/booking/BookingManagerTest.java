package airline.booking;

import airline.exceptions.BookingNotFoundException;
import airline.exceptions.FlightNotFoundException;
import airline.exceptions.InvalidInputException;
import airline.exceptions.SeatNotAvailableException;
import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.DomesticFlight;
import airline.flights.Flight;
import airline.flights.FlightManager;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BookingManagerTest {

    private static final Aircraft A320 = new Aircraft("Airbus A320", 180, 6);
    private static final Airline EGYPTAIR = new Airline("EgyptAir", "MS");
    private static final LocalDateTime DEP = LocalDateTime.of(2027, 8, 1, 12, 0);
    private static final LocalDateTime ARR = LocalDateTime.of(2027, 8, 1, 15, 0);

    private static Flight flight(String id) {
        return new DomesticFlight(id, "CAI", "SSH", DEP, ARR, 300.0, A320, EGYPTAIR);
    }

    private static Passenger passenger(String id) {
        return new RegularPassenger(
                id, "Passenger " + id, id.toLowerCase() + "@airline.com", "+201012345678",
                Person.hashPassword("secret123"), "EG112233", "Egyptian", 1000.0);
    }

    @Test
    void fullLifecycle_createConfirmGetTicketChangeSeatAndCancel()
            throws FlightNotFoundException, SeatNotAvailableException, BookingNotFoundException {
        FlightManager fm = new FlightManager();
        fm.addFlight(flight("FL-1001"));

        AtomicReference<LocalDateTime> now = new AtomicReference<>(DEP.minusDays(2));
        BookingManager bm = new BookingManager(fm, Duration.ofHours(2), now::get);

        Passenger p = passenger("PS-2001");
        SeatMap seatMap = bm.getSeatMap("FL-1001");
        assertSame(seatMap, bm.getSeatMap("fl-1001"));

        Booking booking = bm.createBooking(p, fm.findById("FL-1001"), seatMap.getSeat("10A"));
        assertEquals(BookingStatus.PENDING, booking.getStatus());
        assertFalse(seatMap.getSeat("10A").isAvailable());
        assertTrue(p.getBookingIds().contains(booking.getBookingId()));
        assertThrows(BookingNotFoundException.class, () -> bm.getTicket(booking.getBookingId()));

        // Double booking same seat fails
        assertThrows(SeatNotAvailableException.class,
                () -> bm.createBooking(passenger("PS-2002"), fm.findById("FL-1001"), seatMap.getSeat("10A")));

        // Confirm produces deterministic ticket
        Ticket ticket = bm.confirmBooking(booking.getBookingId(), "PM-5001");
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals("PM-5001", booking.getPaymentId());
        assertEquals(Ticket.deriveTicketId(booking.getBookingId()), ticket.getTicketId());
        assertEquals(ticket, bm.getTicket(booking.getBookingId()));

        // Change seat swaps atomically within same cabin class
        bm.changeSeat(booking.getBookingId(), "11B");
        assertTrue(seatMap.getSeat("10A").isAvailable());
        assertFalse(seatMap.getSeat("11B").isAvailable());
        assertEquals("11B", booking.getSeat().getSeatNumber());

        // Free cross-class upgrade (Economy -> First) is rejected
        assertThrows(InvalidInputException.class, () -> bm.changeSeat(booking.getBookingId(), "1A"));
        assertEquals("11B", booking.getSeat().getSeatNumber());
        assertTrue(seatMap.getSeat("1A").isAvailable());

        // Cancel releases seat and blocks subsequent ticket lookup and double-cancel
        bm.cancelBooking(booking.getBookingId());
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertTrue(seatMap.getSeat("11B").isAvailable());
        assertThrows(BookingNotFoundException.class, () -> bm.getTicket(booking.getBookingId()));
        assertThrows(BookingNotFoundException.class, () -> bm.cancelBooking(booking.getBookingId()));
    }

    @Test
    void cutoffRule_blocksCancelAndChangeSeatInsideMarginAndWhenOnPlaneOrArrived()
            throws FlightNotFoundException, SeatNotAvailableException, BookingNotFoundException {
        FlightManager fm = new FlightManager();
        Flight f = flight("FL-1002");
        fm.addFlight(f);

        AtomicReference<LocalDateTime> now = new AtomicReference<>(DEP.minusHours(3));
        BookingManager bm = new BookingManager(fm, Duration.ofHours(2), now::get);

        Passenger p = passenger("PS-2003");
        SeatMap map = bm.getSeatMap("FL-1002");
        Booking booking = bm.createBooking(p, f, map.getSeat("12A"));
        bm.confirmBooking(booking.getBookingId(), "PM-5002");

        // 3 hours before departure (> 2h cutoff): allowed
        assertTrue(bm.canModifyOrCancel(booking));
        bm.changeSeat(booking.getBookingId(), "12B");
        assertEquals("12B", booking.getSeat().getSeatNumber());

        // 90 minutes before departure (inside 2h cutoff): blocked
        now.set(DEP.minusMinutes(90));
        assertFalse(bm.canModifyOrCancel(booking));
        InvalidInputException cutoffChangeEx = assertThrows(InvalidInputException.class,
                () -> bm.changeSeat(booking.getBookingId(), "12C"));
        assertTrue(cutoffChangeEx.getMessage().contains("2 hours"));
        assertThrows(InvalidInputException.class, () -> bm.cancelBooking(booking.getBookingId()));
        assertEquals("12B", booking.getSeat().getSeatNumber());
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());

        // Exact cutoff boundary (2h before departure): blocked
        now.set(DEP.minusHours(2));
        assertFalse(bm.canModifyOrCancel(booking));
        assertThrows(InvalidInputException.class, () -> bm.cancelBooking(booking.getBookingId()));

        // On the plane / in flight (between departure and arrival): blocked
        now.set(DEP.plusMinutes(30));
        assertFalse(bm.canModifyOrCancel(booking));
        InvalidInputException inFlightEx = assertThrows(InvalidInputException.class,
                () -> bm.cancelBooking(booking.getBookingId()));
        assertTrue(inFlightEx.getMessage().contains("already departed"));
        assertThrows(InvalidInputException.class,
                () -> bm.changeSeat(booking.getBookingId(), "12C"));

        // After arrival: blocked
        now.set(ARR.plusMinutes(10));
        assertFalse(bm.canModifyOrCancel(booking));
        InvalidInputException arrivedEx = assertThrows(InvalidInputException.class,
                () -> bm.cancelBooking(booking.getBookingId()));
        assertTrue(arrivedEx.getMessage().contains("already arrived"));
    }

    @Test
    void pendingBooking_canStillBeCancelledDuringRollbackEvenNearDeparture()
            throws FlightNotFoundException, SeatNotAvailableException, BookingNotFoundException {
        FlightManager fm = new FlightManager();
        Flight f = flight("FL-1003");
        fm.addFlight(f);

        AtomicReference<LocalDateTime> now = new AtomicReference<>(DEP.minusMinutes(30));
        BookingManager bm = new BookingManager(fm, Duration.ofHours(2), now::get);

        SeatMap map = bm.getSeatMap("FL-1003");
        Booking pending = bm.createBooking(passenger("PS-2004"), f, map.getSeat("14A"));
        assertFalse(map.getSeat("14A").isAvailable());

        // Unpaid PENDING checkout rollback frees the seat
        bm.cancelBooking(pending.getBookingId());
        assertEquals(BookingStatus.CANCELLED, pending.getStatus());
        assertTrue(map.getSeat("14A").isAvailable());
    }

    @Test
    void changeSeat_failedTargetReservationKeepsOriginalSeat()
            throws FlightNotFoundException, SeatNotAvailableException, BookingNotFoundException {
        FlightManager fm = new FlightManager();
        Flight f = flight("FL-1004");
        fm.addFlight(f);

        AtomicReference<LocalDateTime> now = new AtomicReference<>(DEP.minusDays(1));
        BookingManager bm = new BookingManager(fm, Duration.ofHours(2), now::get);

        SeatMap map = bm.getSeatMap("FL-1004");
        Booking b1 = bm.createBooking(passenger("PS-2005"), f, map.getSeat("10A"));
        Booking b2 = bm.createBooking(passenger("PS-2006"), f, map.getSeat("10B"));
        bm.confirmBooking(b1.getBookingId(), "PM-5010");
        bm.confirmBooking(b2.getBookingId(), "PM-5011");

        assertThrows(SeatNotAvailableException.class, () -> bm.changeSeat(b1.getBookingId(), "10B"));
        assertThrows(SeatNotAvailableException.class, () -> bm.changeSeat(b1.getBookingId(), "99Z"));
        assertEquals("10A", b1.getSeat().getSeatNumber());
        assertFalse(map.getSeat("10A").isAvailable());
        assertFalse(map.getSeat("10B").isAvailable());
    }

    @Test
    void restoreBooking_reservesOnlyConfirmedAndSharesSeatInstance()
            throws FlightNotFoundException, SeatNotAvailableException, BookingNotFoundException {
        FlightManager fm = new FlightManager();
        Flight f = flight("FL-1005");
        fm.addFlight(f);

        BookingManager bm = new BookingManager(fm);
        SeatMap map = bm.getSeatMap("FL-1005");
        Passenger p = passenger("PS-2007");

        Seat confirmedSeat = map.getSeat("5A");
        Seat cancelledSeat = map.getSeat("5B");
        Seat pendingSeat = map.getSeat("5C");

        Booking confirmed = new Booking("BK-4901", p, f, confirmedSeat, BookingStatus.CONFIRMED, DEP.minusDays(5));
        Booking cancelled = new Booking("BK-4902", p, f, cancelledSeat, BookingStatus.CANCELLED, DEP.minusDays(5));
        Booking pending = new Booking("BK-4903", p, f, pendingSeat, BookingStatus.PENDING, DEP.minusDays(5));

        bm.restoreBooking(confirmed);
        bm.restoreBooking(cancelled);
        bm.restoreBooking(pending);

        assertFalse(map.getSeat("5A").isAvailable());
        assertTrue(map.getSeat("5B").isAvailable());
        assertTrue(map.getSeat("5C").isAvailable());
        assertSame(map.getSeat("5A"), bm.findBookingById("BK-4901").getSeat());
        assertEquals(List.of().size(), bm.getBookingsByPassenger("UNKNOWN").size());
        assertEquals(3, bm.getBookingsByPassenger("PS-2007").size());
        assertEquals(3, bm.getAllBookings().size());
    }
}
