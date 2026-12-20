package airline.storage;

import airline.ReservationSystem;
import airline.booking.Booking;
import airline.booking.BookingStatus;
import airline.booking.Seat;
import airline.exceptions.InvalidInputException;
import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.CharterFlight;
import airline.flights.DomesticFlight;
import airline.flights.Flight;
import airline.flights.InternationalFlight;
import airline.payment.CashPayment;
import airline.payment.CreditCardPayment;
import airline.payment.Payment;
import airline.payment.PaymentStatus;
import airline.payment.WalletPayment;
import airline.users.Admin;
import airline.users.FrequentFlyer;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import airline.users.VIPPassenger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageTest {

    @TempDir
    Path tempDir;

    private static final LocalDateTime DEP = LocalDateTime.of(2027, 8, 10, 9, 0);
    private static final LocalDateTime ARR = LocalDateTime.of(2027, 8, 10, 12, 30);

    @Test
    void saveAndLoad_flightsAllThreeTypes_preservesSubclassFields() throws Exception {
        ReservationSystem rs = new ReservationSystem();
        Aircraft a320 = new Aircraft("Airbus A320", 180, 6);
        Airline airline = new Airline("EgyptAir, \"National\"", "MS");

        rs.getFlightManager().addFlight(new DomesticFlight(
                "FL-1001", "CAI", "SSH", DEP, ARR, 180.0, a320, airline));
        rs.getFlightManager().addFlight(new InternationalFlight(
                "FL-1002", "CAI", "LHR", DEP, ARR, 480.0, a320, airline, true, 95.5));
        rs.getFlightManager().addFlight(new CharterFlight(
                "FL-1003", "DXB", "CDG", DEP, ARR, 900.0, a320, airline, 2200.0, 6));

        FileStorage storage = new FileStorage(tempDir);
        storage.saveAll(rs);

        ReservationSystem loaded = new ReservationSystem();
        storage.loadAll(loaded);

        assertEquals(3, loaded.getFlightManager().getAllFlights().size());

        Flight f1 = loaded.getFlightManager().findById("FL-1001");
        assertInstanceOf(DomesticFlight.class, f1);
        assertEquals("EgyptAir, \"National\"", f1.getAirline().getName());

        InternationalFlight f2 = assertInstanceOf(InternationalFlight.class,
                loaded.getFlightManager().findById("FL-1002"));
        assertTrue(f2.isVisaRequired());
        assertEquals(95.5, f2.getTaxes(), 0.0001);

        CharterFlight f3 = assertInstanceOf(CharterFlight.class,
                loaded.getFlightManager().findById("FL-1003"));
        assertEquals(2200.0, f3.getFixedPrice(), 0.0001);
        assertEquals(6, f3.getMinPassengers());
    }

    @Test
    void saveAndLoad_usersAllTiersAndAdmins_preservesHashesWalletsAndSpecialNames() throws Exception {
        ReservationSystem rs = new ReservationSystem();
        rs.getUserManager().register(new RegularPassenger(
                "PS-2001", "Ali, \"Sara\" Hassan", "sara@airline.com", "+201000000001",
                Person.hashPassword("pass1234"), "EG111111", "Egyptian", 250.75));
        rs.getUserManager().register(new FrequentFlyer(
                "PS-2002", "Omar Flyer", "omar@airline.com", "+201000000002",
                Person.hashPassword("pass1234"), "EG222222", "Egyptian", 500.0, 14500));
        rs.getUserManager().register(new VIPPassenger(
                "PS-2003", "Eiad VIP", "eiad@airline.com", "+201000000003",
                Person.hashPassword("pass1234"), "EG333333", "Egyptian", 1250.50, 35));
        rs.getUserManager().register(new Admin(
                "AD-3001", "System Admin", "admin@airline.com", "+201000000004",
                Person.hashPassword("admin123")));

        FileStorage storage = new FileStorage(tempDir);
        storage.saveAll(rs);

        ReservationSystem loaded = new ReservationSystem();
        storage.loadAll(loaded);

        assertEquals(4, loaded.getUserManager().getAllUsers().size());
        Passenger sara = loaded.getUserManager().findById("PS-2001");
        assertEquals("Ali, \"Sara\" Hassan", sara.getName());
        assertEquals(250.75, sara.getWalletBalance(), 0.0001);

        FrequentFlyer omar = assertInstanceOf(FrequentFlyer.class, loaded.getUserManager().findById("PS-2002"));
        assertEquals(14500, omar.getMiles());

        VIPPassenger eiad = assertInstanceOf(VIPPassenger.class, loaded.getUserManager().findById("PS-2003"));
        assertEquals(35, eiad.getExtraBaggage());
        assertEquals(1250.50, eiad.getWalletBalance(), 0.0001);

        Person admin = loaded.getUserManager().login("admin@airline.com", "admin123");
        assertInstanceOf(Admin.class, admin);
    }

    @Test
    void saveAndLoad_bookingsAndPayments_convertsPendingSharesSeatAndDoesNotRechargeWallet() throws Exception {
        ReservationSystem rs = new ReservationSystem();
        Flight flight = new DomesticFlight(
                "FL-1010", "CAI", "LXR", DEP, ARR, 200.0,
                new Aircraft("Airbus A320", 180, 6), new Airline("EgyptAir", "MS"));
        Passenger eiad = new VIPPassenger(
                "PS-2010", "Eiad", "eiad@airline.com", "+201012345678",
                Person.hashPassword("pass1234"), "EG445566", "Egyptian", 1000.0, 30);
        rs.getFlightManager().addFlight(flight);
        rs.getUserManager().register(eiad);

        // create one confirmed booking paid by wallet, one pending booking, and one card payment + cash payment
        Seat seat10A = rs.getBookingManager().getSeatMap("FL-1010").getSeat("10A");
        Booking confirmed = rs.getBookingManager().createBooking(eiad, flight, seat10A);
        Payment walletPay = rs.getPaymentManager().pay(confirmed, new WalletPayment(eiad));
        rs.getBookingManager().confirmBooking(confirmed.getBookingId(), walletPay.getPaymentId());

        Seat seat10B = rs.getBookingManager().getSeatMap("FL-1010").getSeat("10B");
        Booking pending = rs.getBookingManager().createBooking(eiad, flight, seat10B);

        Seat seat10C = rs.getBookingManager().getSeatMap("FL-1010").getSeat("10C");
        Booking cardBooking = rs.getBookingManager().createBooking(eiad, flight, seat10C);
        String futureExp = YearMonth.now().plusYears(2).format(DateTimeFormatter.ofPattern("MM/yy"));
        Payment cardPay = rs.getPaymentManager().pay(
                cardBooking, new CreditCardPayment(eiad, "4242424242424242", futureExp));
        rs.getBookingManager().confirmBooking(cardBooking.getBookingId(), cardPay.getPaymentId());

        Seat seat10D = rs.getBookingManager().getSeatMap("FL-1010").getSeat("10D");
        Booking cashBooking = rs.getBookingManager().createBooking(eiad, flight, seat10D);
        Payment cashPay = rs.getPaymentManager().pay(cashBooking, new CashPayment(eiad));
        rs.getBookingManager().confirmBooking(cashBooking.getBookingId(), cashPay.getPaymentId());

        double expectedWallet = eiad.getWalletBalance();

        FileStorage storage = new FileStorage(tempDir);
        storage.saveAll(rs);

        ReservationSystem loaded = new ReservationSystem();
        storage.loadAll(loaded);

        Passenger eiadLoaded = loaded.getUserManager().findById("PS-2010");
        assertEquals(expectedWallet, eiadLoaded.getWalletBalance(), 0.0001);

        Booking loadedConfirmed = loaded.getBookingManager().findBookingById(confirmed.getBookingId());
        assertEquals(BookingStatus.CONFIRMED, loadedConfirmed.getStatus());
        assertEquals(walletPay.getPaymentId(), loadedConfirmed.getPaymentId());
        assertFalse(loaded.getBookingManager().getSeatMap("FL-1010").getSeat("10A").isAvailable());
        assertSame(loadedConfirmed.getSeat(), loaded.getBookingManager().getSeatMap("FL-1010").getSeat("10A"));
        assertTrue(eiadLoaded.getBookingIds().contains(confirmed.getBookingId()));

        // pending booking must come back cancelled with its seat released
        Booking loadedPending = loaded.getBookingManager().findBookingById(pending.getBookingId());
        assertEquals(BookingStatus.CANCELLED, loadedPending.getStatus());
        assertTrue(loaded.getBookingManager().getSeatMap("FL-1010").getSeat("10B").isAvailable());

        assertEquals(3, loaded.getPaymentManager().getAllPayments().size());
        CreditCardPayment loadedCard = assertInstanceOf(CreditCardPayment.class,
                loaded.getPaymentManager().findByBookingId(cardBooking.getBookingId()));
        assertEquals("4242424242424242", loadedCard.getCardNumber());
        assertEquals(PaymentStatus.COMPLETED, loadedCard.getStatus());
    }

    @Test
    void missingDirStartsEmptyWithoutCreatingFolderAndCorruptCsvThrowsCleanError() throws Exception {
        Path missing = tempDir.resolve("does-not-exist");
        ReservationSystem emptyRs = new ReservationSystem();

        assertDoesNotThrow(() -> new FileStorage(missing).loadAll(emptyRs));
        assertTrue(Files.notExists(missing));
        assertTrue(emptyRs.getFlightManager().getAllFlights().isEmpty());

        // corrupt flights.csv should raise InvalidInputException instead of crashing with raw parse error
        Path corruptDir = tempDir.resolve("corrupt");
        Files.createDirectories(corruptDir);
        Files.writeString(corruptDir.resolve("flights.csv"),
                "header\nbad,row,only,four\n", StandardCharsets.UTF_8);

        assertThrows(InvalidInputException.class,
                () -> new FileStorage(corruptDir).loadAll(new ReservationSystem()));
        assertThrows(InvalidInputException.class, () -> new FileStorage((Path) null));
        assertThrows(InvalidInputException.class, () -> new FileStorage("  "));
        assertThrows(InvalidInputException.class, () -> new FileStorage(tempDir).saveAll(null));
        assertThrows(InvalidInputException.class, () -> new FileStorage(tempDir).loadAll(null));

        // Lenient loader skips only the bad row while preserving valid flights & backupExistingCsvs preserves files
        Path mixedDir = tempDir.resolve("mixed");
        ReservationSystem validRs = new ReservationSystem();
        validRs.getFlightManager().addFlight(new DomesticFlight(
                "FL-9999", "CAI", "SSH", DEP, ARR, 180.0,
                new Aircraft("Airbus A320", 180, 6), new Airline("EgyptAir", "MS")));
        FileStorage mixedStorage = new FileStorage(mixedDir);
        mixedStorage.saveAll(validRs);
        Files.writeString(mixedDir.resolve("flights.csv"),
                Files.readString(mixedDir.resolve("flights.csv"), StandardCharsets.UTF_8)
                        + "BAD,TYPO,ROW\n", StandardCharsets.UTF_8);

        ReservationSystem recovered = new ReservationSystem();
        var warnings = mixedStorage.loadAllLenient(recovered);
        assertEquals(1, warnings.size());
        assertEquals(1, recovered.getFlightManager().getAllFlights().size());

        Path backup = mixedStorage.backupExistingCsvs();
        assertNotNull(backup);
        assertTrue(Files.isRegularFile(backup.resolve("flights.csv")));

        // Skipped booking ID must still be observed so a new booking never reuses its ID while old payment exists
        Path skippedDir = tempDir.resolve("skipped-booking-id");
        Files.createDirectories(skippedDir);
        Files.writeString(skippedDir.resolve("bookings.csv"),
                "bookingId,passengerId,flightId,seatNumber,status,createdAt,paymentId\n"
                        + "BK-9500,PS-MISSING,FL-MISSING,10A,CONFIRMED," + DEP + ",PM-9500\n",
                StandardCharsets.UTF_8);
        var skippedWarnings = new FileStorage(skippedDir).loadAllLenient(new ReservationSystem());
        assertEquals(1, skippedWarnings.size());
        assertNotEquals("BK-9500", airline.util.IdGenerator.next("BK", 4001));
    }
}
