package airline;

import static org.junit.jupiter.api.Assertions.*;

import airline.booking.Booking;
import airline.booking.BookingStatus;
import airline.payment.WalletPayment;
import airline.storage.DataSeeder;
import airline.storage.FileStorage;
import airline.users.Passenger;
import airline.users.Person;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// The persistence round-trip test required by the shared contract.
class PersistenceRoundTripTest {

    @TempDir Path dir;

    @Test
    void saveRestartLoad_keepsEverything() throws Exception {
        // seed, log in, one paid booking, one cancelled booking, a deposit
        ReservationSystem rs = new ReservationSystem();
        new DataSeeder().seed(rs);
        Person who = rs.getUserManager().login("ziad@airline.com", "pass1234");
        Passenger ziad = (Passenger) who;
        Booking paid = rs.bookAndPay(ziad, "FL-1003", "10A", new WalletPayment(ziad));
        Booking cancelled = rs.holdSeat(ziad, "FL-1003", "10B");
        rs.cancelBooking(cancelled.getBookingId());
        ziad.deposit(100.0);
        double walletBefore = ziad.getWalletBalance();

        // save, pretend to restart, load
        FileStorage storage = new FileStorage(dir);
        storage.saveAll(rs);
        resetIdGenerator();
        ReservationSystem rs2 = new ReservationSystem();
        storage.loadAll(rs2);

        // check everything came back
        Passenger ziad2 = rs2.getUserManager().findById("PS-2003");
        assertEquals(walletBefore, ziad2.getWalletBalance(), 0.001);
        assertNotNull(rs2.getUserManager().login("admin@airline.com", "admin123"));   // admins saved too
        assertEquals(BookingStatus.CONFIRMED, rs2.getBookingManager().findBookingById(paid.getBookingId()).getStatus());
        assertEquals(BookingStatus.CANCELLED, rs2.getBookingManager().findBookingById(cancelled.getBookingId()).getStatus());
        assertFalse(rs2.getBookingManager().getSeatMap("FL-1003").getSeat("10A").isAvailable());
        assertTrue(rs2.getBookingManager().getSeatMap("FL-1003").getSeat("10B").isAvailable());
        assertNotNull(rs2.getBookingManager().getTicket(paid.getBookingId()));
        assertEquals(paid.getBookingId().replace("BK-", "").length(), 4);

        // the booking and the seat map share one Seat object
        assertSame(rs2.getBookingManager().findBookingById(paid.getBookingId()).getSeat(),
                rs2.getBookingManager().getSeatMap("FL-1003").getSeat("10A"));

        // a new booking must not reuse a loaded ID
        Booking fresh = rs2.holdSeat(ziad2, "FL-1003", "11A");
        assertNotEquals(paid.getBookingId(), fresh.getBookingId());
        assertNotEquals(cancelled.getBookingId(), fresh.getBookingId());
        assertEquals(3, rs2.getBookingManager().getAllBookings().size());
    }

    @Test
    void pendingBookingNeverSurvivesALoad() throws Exception {
        ReservationSystem rs = new ReservationSystem();
        new DataSeeder().seed(rs);
        Passenger sara = rs.getUserManager().findById("PS-2001");
        Booking pending = rs.holdSeat(sara, "FL-1003", "12A");

        FileStorage storage = new FileStorage(dir);
        storage.saveAll(rs);
        ReservationSystem rs2 = new ReservationSystem();
        storage.loadAll(rs2);

        assertEquals(BookingStatus.CANCELLED, rs2.getBookingManager().findBookingById(pending.getBookingId()).getStatus());
        assertTrue(rs2.getBookingManager().getSeatMap("FL-1003").getSeat("12A").isAvailable());
    }

    @Test
    void commasAndQuotesInNamesDoNotCorruptCsv() throws Exception {
        ReservationSystem rs = new ReservationSystem();
        new DataSeeder().seed(rs);
        rs.getUserManager().findById("PS-2001").setName("Ali, \"Sara\" Hassan");
        FileStorage storage = new FileStorage(dir);
        storage.saveAll(rs);
        ReservationSystem rs2 = new ReservationSystem();
        storage.loadAll(rs2);
        assertEquals("Ali, \"Sara\" Hassan", rs2.getUserManager().findById("PS-2001").getName());
    }

    @Test
    void missingFilesStartEmptyWithoutCrashing() {
        ReservationSystem rs = new ReservationSystem();
        assertDoesNotThrow(() -> new FileStorage(dir.resolve("nothing-here")).loadAll(rs));
        assertTrue(rs.getFlightManager().getAllFlights().isEmpty());
        assertTrue(Files.notExists(dir.resolve("nothing-here")));
    }

    // Clears IdGenerator so it behaves like a fresh start.
    @SuppressWarnings("unchecked")
    private static void resetIdGenerator() throws Exception {
        Field f = airline.util.IdGenerator.class.getDeclaredField("highest");
        f.setAccessible(true);
        ((Map<String, Integer>) f.get(null)).clear();
    }
}
