package airline;

import static org.junit.jupiter.api.Assertions.*;

import airline.booking.Booking;
import airline.booking.BookingStatus;
import airline.booking.Seat;
import airline.booking.Ticket;
import airline.flights.Flight;
import airline.flights.FlightComparators;
import airline.payment.CardNetwork;
import airline.payment.Invoice;
import airline.payment.Payment;
import airline.payment.PaymentStatus;
import airline.preview.AirportTable;
import airline.preview.StampRecord;
import airline.storage.DataSeeder;
import airline.storage.FileStorage;
import airline.ui.BookingServiceAdapter;
import airline.ui.BookingStampSource;
import airline.ui.MyBookingsPanel;
import airline.ui.PaymentPanel;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import airline.util.IdGenerator;
import airline.util.SortUtils;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// tests the full 5 module pipeline end to end along with csv save and reload
class FullPipelineIntegrationTest {

    @TempDir Path tempDir;

    @Test
    void fullPipeline_seedRegisterSearchBookPayTicketMutateAndReloadFromCsv() throws Exception {
        ReservationSystem rs = new ReservationSystem();
        new DataSeeder().seed(rs);
        FileStorage storage = new FileStorage(tempDir);
        storage.saveAll(rs);

        // every seeded flight should resolve on the live radar airport table
        for (Flight f : rs.getFlightManager().getAllFlights()) {
            assertNotNull(AirportTable.resolve(f.getOrigin()), "missing origin airport: " + f.getOrigin());
            assertNotNull(AirportTable.resolve(f.getDestination()), "missing dest airport: " + f.getDestination());
        }

        // register a brand new passenger using IdGenerator just like LoginPanel in MainFrame does
        String newId = IdGenerator.next("PS", 2001);
        Passenger nada = new RegularPassenger(
                newId,
                "Nada Tarek",
                "nada@airline.com",
                "+201099887766",
                Person.hashPassword("secret123"),
                "EG776655",
                "Egyptian",
                1500.0);
        rs.getUserManager().register(nada);
        Person loggedIn = rs.getUserManager().login("nada@airline.com", "secret123");
        assertEquals(newId, loggedIn.getId());

        // search flights from cairo and sort by price using module 1 directly
        List<Flight> cairoFlights = rs.getFlightManager().search("CAI", "", (java.time.LocalDate) null);
        assertEquals(2, cairoFlights.size());
        SortUtils.sort(cairoFlights, FlightComparators.byPrice());
        Flight domestic = cairoFlights.get(0);
        Flight international = cairoFlights.get(1);
        assertEquals("FL-1003", domestic.getFlightId());
        assertEquals("FL-1001", international.getFlightId());

        // hold a seat via BookingManager (same path as BookingPanel) then pay by credit card via PaymentPanel
        Seat econSeat = rs.getBookingManager().getSeatMap(domestic.getFlightId()).getSeat("10A");
        Booking cardBooking = rs.getBookingManager().createBooking(nada, domestic, econSeat);
        assertEquals(BookingStatus.PENDING, cardBooking.getStatus());

        String futureExp = YearMonth.now().plusYears(2).format(DateTimeFormatter.ofPattern("MM/yy"));
        assertEquals(CardNetwork.VISA, CardNetwork.detect("4242424242424242"));
        Invoice cardInvoice = PaymentPanel.executePayment(
                rs.getPaymentManager(), cardBooking, PaymentPanel.METHOD_CARD, "4242424242424242", futureExp);
        rs.confirmPaid(cardBooking, cardInvoice.getPayment());
        assertEquals(BookingStatus.CONFIRMED, cardBooking.getStatus());

        // deterministic ticket + passport stamp including Sharm El Sheikh (SSH)
        Ticket ticket = rs.getBookingManager().getTicket(cardBooking.getBookingId());
        assertNotNull(ticket);
        List<StampRecord> stamps = new BookingStampSource(rs).stampsFor(nada);
        assertEquals(1, stamps.size());
        assertEquals("EG", stamps.get(0).getCountryCode());

        // second booking paid with wallet so we can test BookingServiceAdapter changeSeat + cancel/refund callback
        Seat bizSeat = rs.getBookingManager().getSeatMap(international.getFlightId()).getSeat("4A");
        Booking walletBooking = rs.getBookingManager().createBooking(nada, international, bizSeat);
        double walletBefore = nada.getWalletBalance();
        Invoice walletInvoice = PaymentPanel.executePayment(
                rs.getPaymentManager(), walletBooking, PaymentPanel.METHOD_WALLET, null, null);
        rs.confirmPaid(walletBooking, walletInvoice.getPayment());
        assertTrue(nada.getWalletBalance() < walletBefore);

        AtomicInteger saveHits = new AtomicInteger(0);
        BookingServiceAdapter adapter = new BookingServiceAdapter(rs, () -> {
            saveHits.incrementAndGet();
            storage.saveAll(rs);
        });

        // change seat on card booking and verify callback fired
        adapter.changeSeat(cardBooking.getBookingId(), "10B");
        assertEquals("10B", rs.getBookingManager().findBookingById(cardBooking.getBookingId()).getSeat().getSeatNumber());
        assertTrue(rs.getBookingManager().getSeatMap(domestic.getFlightId()).getSeat("10A").isAvailable());
        assertFalse(rs.getBookingManager().getSeatMap(domestic.getFlightId()).getSeat("10B").isAvailable());

        MyBookingsPanel.TicketSummary summary = adapter.getTicket(cardBooking.getBookingId());
        assertEquals("10B", summary.getSeatNumber());

        // cancel wallet booking through adapter and verify full refund + callback fired
        adapter.cancelBooking(walletBooking.getBookingId());
        assertEquals(walletBefore, nada.getWalletBalance(), 0.01);
        assertEquals(2, saveHits.get());
        assertEquals(BookingStatus.CANCELLED, walletBooking.getStatus());

        // save all csv files and verify all four files exist on disk
        storage.saveAll(rs);
        assertTrue(Files.isRegularFile(tempDir.resolve("flights.csv")));
        assertTrue(Files.isRegularFile(tempDir.resolve("users.csv")));
        assertTrue(Files.isRegularFile(tempDir.resolve("bookings.csv")));
        assertTrue(Files.isRegularFile(tempDir.resolve("payments.csv")));

        // simulate full app restart and verify everything restores cleanly from csv
        resetIdGenerator();
        ReservationSystem restarted = new ReservationSystem();
        storage.loadAll(restarted);

        Passenger restoredNada = restarted.getUserManager().findById(newId);
        assertEquals("Nada Tarek", restoredNada.getName());
        assertEquals(walletBefore, restoredNada.getWalletBalance(), 0.01);
        assertNotNull(restarted.getUserManager().login("nada@airline.com", "secret123"));

        Booking restoredCardBooking = restarted.getBookingManager().findBookingById(cardBooking.getBookingId());
        assertEquals(BookingStatus.CONFIRMED, restoredCardBooking.getStatus());
        assertEquals("10B", restoredCardBooking.getSeat().getSeatNumber());
        assertFalse(restarted.getBookingManager().getSeatMap(domestic.getFlightId()).getSeat("10B").isAvailable());
        assertTrue(restarted.getBookingManager().getSeatMap(domestic.getFlightId()).getSeat("10A").isAvailable());
        assertNotNull(restarted.getBookingManager().getTicket(cardBooking.getBookingId()));

        Booking restoredWalletBooking = restarted.getBookingManager().findBookingById(walletBooking.getBookingId());
        assertEquals(BookingStatus.CANCELLED, restoredWalletBooking.getStatus());
        assertTrue(restarted.getBookingManager().getSeatMap(international.getFlightId()).getSeat("4A").isAvailable());

        Payment restoredCardPayment = restarted.getPaymentManager().findByBookingId(cardBooking.getBookingId());
        Payment restoredWalletPayment = restarted.getPaymentManager().findByBookingId(walletBooking.getBookingId());
        assertEquals(PaymentStatus.COMPLETED, restoredCardPayment.getStatus());
        assertEquals(PaymentStatus.REFUNDED, restoredWalletPayment.getStatus());

        // next generated ids after restart must never collide with loaded ids
        assertNotEquals(newId, IdGenerator.next("PS", 2001));
    }

    @SuppressWarnings("unchecked")
    private static void resetIdGenerator() throws Exception {
        Field f = IdGenerator.class.getDeclaredField("highest");
        f.setAccessible(true);
        ((Map<String, Integer>) f.get(null)).clear();
    }
}
