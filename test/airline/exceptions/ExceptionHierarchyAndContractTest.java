package airline.exceptions;

import airline.booking.Booking;
import airline.booking.BookingManager;
import airline.booking.BookingStatus;
import airline.booking.EconomySeat;
import airline.booking.Seat;
import airline.booking.SeatMap;
import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.DomesticFlight;
import airline.flights.Flight;
import airline.flights.FlightManager;
import airline.payment.CreditCardPayment;
import airline.payment.PaymentManager;
import airline.payment.PricingService;
import airline.payment.WalletPayment;
import airline.users.Admin;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import airline.users.UserManager;
import airline.users.Validator;
import airline.util.SortUtils;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExceptionHierarchyAndContractTest {

    // checks the checked vs unchecked split required by contract v2.1 across all 8 exception classes
    @Test
    void exceptionHierarchy_enforcesCheckedVsUncheckedSplit() {
        List<Class<?>> checkedExceptions = List.of(
                AirlineException.class,
                FlightNotFoundException.class,
                SeatNotAvailableException.class,
                BookingNotFoundException.class,
                InvalidPassengerException.class,
                PaymentFailedException.class,
                InsufficientFundsException.class);

        for (Class<?> exClass : checkedExceptions) {
            assertTrue(Exception.class.isAssignableFrom(exClass), exClass.getSimpleName() + " should extend Exception");
            assertFalse(RuntimeException.class.isAssignableFrom(exClass), exClass.getSimpleName() + " should be checked");
            assertTrue(AirlineException.class.isAssignableFrom(exClass), exClass.getSimpleName() + " should extend AirlineException");
        }

        // InsufficientFundsException must be catchable as PaymentFailedException and AirlineException
        assertTrue(PaymentFailedException.class.isAssignableFrom(InsufficientFundsException.class));

        // InvalidInputException is the only unchecked exception in the package
        assertTrue(RuntimeException.class.isAssignableFrom(InvalidInputException.class));
        assertFalse(AirlineException.class.isAssignableFrom(InvalidInputException.class));
    }

    // verifies module 1 throws checked FlightNotFoundException for missing ids and unchecked InvalidInputException for bad inputs
    @Test
    void module1_flightExceptions_followContract() {
        FlightManager flightManager = new FlightManager();

        FlightNotFoundException missingFind = assertThrows(
                FlightNotFoundException.class, () -> flightManager.findById("FL-9999"));
        assertEquals("FL-9999", missingFind.getFlightId());
        assertTrue(missingFind instanceof AirlineException);

        FlightNotFoundException missingRemove = assertThrows(
                FlightNotFoundException.class, () -> flightManager.removeFlight("FL-8888"));
        assertEquals("FL-8888", missingRemove.getFlightId());

        assertThrows(InvalidInputException.class, () -> flightManager.findById("  "));
        assertThrows(InvalidInputException.class, () -> flightManager.addFlight(null));
        assertThrows(InvalidInputException.class, () -> SortUtils.sort(null));
    }

    // verifies module 2 throws checked InvalidPassengerException / InsufficientFundsException and unchecked InvalidInputException
    @Test
    void module2_userAndWalletExceptions_followContract() {
        UserManager userManager = new UserManager();
        Admin admin = new Admin("AD-3001", "Admin", "admin@airline.com", "+201000000001", Person.hashPassword("admin123"));
        Passenger passenger = new RegularPassenger(
                "PS-2001", "Laila", "laila@airline.com", "+201000000002",
                Person.hashPassword("secret123"), "EG123456", "Egyptian", 40.0);
        userManager.register(admin);
        userManager.register(passenger);

        InvalidPassengerException unknown = assertThrows(
                InvalidPassengerException.class, () -> userManager.findById("PS-9999"));
        assertEquals("PS-9999", unknown.getPassengerId());

        // trying to find an admin through findById must also throw InvalidPassengerException
        InvalidPassengerException adminLookup = assertThrows(
                InvalidPassengerException.class, () -> userManager.findById("AD-3001"));
        assertEquals("AD-3001", adminLookup.getPassengerId());

        InvalidPassengerException missingRemove = assertThrows(
                InvalidPassengerException.class, () -> userManager.removeUser("PS-7777"));
        assertEquals("PS-7777", missingRemove.getPassengerId());

        // login, duplicate register, and validator all throw unchecked InvalidInputException
        String futureExpiry = YearMonth.now().plusYears(2).format(DateTimeFormatter.ofPattern("MM/yy"));
        assertThrows(InvalidInputException.class, () -> userManager.login("laila@airline.com", "wrongPass"));
        assertThrows(InvalidInputException.class, () -> Validator.validateEmail("not-an-email"));
        assertThrows(InvalidInputException.class, () -> Validator.validateCard("4242424242424241", futureExpiry));
        assertThrows(InvalidInputException.class, () -> passenger.deposit(0.0));

        // wallet withdraw throws checked InsufficientFundsException which is a PaymentFailedException
        InsufficientFundsException lowFunds = assertThrows(
                InsufficientFundsException.class, () -> passenger.withdraw(100.0));
        assertTrue(lowFunds instanceof PaymentFailedException);
        assertEquals(40.0, lowFunds.getBalance(), 0.0001);
        assertEquals(100.0, lowFunds.getAmount(), 0.0001);
    }

    // verifies real module 3 BookingManager and SeatMap throw the expected checked exceptions
    @Test
    void module3_bookingAndSeatExceptions_followContract() throws Exception {
        FlightManager flightManager = new FlightManager();
        Flight flight = new DomesticFlight(
                "FL-1088", "CAI", "SSH",
                LocalDateTime.now().plusDays(3), LocalDateTime.now().plusDays(3).plusHours(2),
                200.0, new Aircraft("Airbus A320", 180, 6), new Airline("EgyptAir", "MS"));
        flightManager.addFlight(flight);

        BookingManager bookingManager = new BookingManager(flightManager);
        Passenger passenger = new RegularPassenger(
                "PS-2088", "Mona", "mona@airline.com", "+201012345678",
                Person.hashPassword("secret123"), "EG112233", "Egyptian", 500.0);

        // missing flight throws FlightNotFoundException
        FlightNotFoundException missingFlight = assertThrows(
                FlightNotFoundException.class, () -> bookingManager.getSeatMap("FL-9999"));
        assertEquals("FL-9999", missingFlight.getFlightId());

        // unknown seat and double-booked seat both throw SeatNotAvailableException
        SeatMap map = bookingManager.getSeatMap("FL-1088");
        SeatNotAvailableException unknownSeat = assertThrows(
                SeatNotAvailableException.class, () -> map.getSeat("99Z"));
        assertEquals("99Z", unknownSeat.getSeatNumber());

        Seat seat10A = map.getSeat("10A");
        Booking pending = bookingManager.createBooking(passenger, flight, seat10A);
        SeatNotAvailableException takenSeat = assertThrows(
                SeatNotAvailableException.class, () -> bookingManager.createBooking(passenger, flight, seat10A));
        assertEquals("10A", takenSeat.getSeatNumber());

        // unknown booking id and getTicket on a PENDING booking both throw BookingNotFoundException
        BookingNotFoundException missingBooking = assertThrows(
                BookingNotFoundException.class, () -> bookingManager.findBookingById("BK-9999"));
        assertEquals("BK-9999", missingBooking.getBookingId());

        BookingNotFoundException unconfirmedTicket = assertThrows(
                BookingNotFoundException.class, () -> bookingManager.getTicket(pending.getBookingId()));
        assertEquals(pending.getBookingId(), unconfirmedTicket.getBookingId());
    }

    // verifies module 4 payment validation conversion, wallet propagation, refund missing error, and single catch pattern
    @Test
    void module4_paymentExceptionChain_andUnifiedCatch_followContract() {
        PaymentManager paymentManager = new PaymentManager();
        Passenger passenger = new RegularPassenger(
                "PS-2099", "Eiad", "eiad@airline.com", "+201012345678",
                Person.hashPassword("secret123"), "EG654321", "Egyptian", 50.0);
        Flight flight = new DomesticFlight(
                "FL-1099", "CAI", "SSH",
                LocalDateTime.of(2027, 6, 1, 9, 0),
                LocalDateTime.of(2027, 6, 1, 10, 30),
                200.0, new Aircraft("A320", 150, 6), new Airline("EgyptAir", "MS"));
        Booking booking = new Booking(
                "BK-4099", passenger, flight, new EconomySeat("10A"),
                BookingStatus.PENDING, LocalDateTime.of(2027, 5, 20, 12, 0));

        // card check converts unchecked InvalidInputException to checked PaymentFailedException with the same message
        String pastExpiry = YearMonth.now().minusMonths(1).format(DateTimeFormatter.ofPattern("MM/yy"));
        CreditCardPayment expiredCard = new CreditCardPayment(passenger, "4242424242424242", pastExpiry);
        PaymentFailedException cardEx = assertThrows(
                PaymentFailedException.class, () -> paymentManager.pay(booking, expiredCard));
        assertEquals("Card is expired.", cardEx.getMessage());
        assertInstanceOf(InvalidInputException.class, cardEx.getCause());

        // wallet payment propagates InsufficientFundsException catchable as PaymentFailedException
        PaymentFailedException walletEx = assertThrows(
                PaymentFailedException.class, () -> paymentManager.pay(booking, new WalletPayment(passenger)));
        assertInstanceOf(InsufficientFundsException.class, walletEx);

        // refund with no stored payment throws PaymentFailedException
        assertThrows(PaymentFailedException.class, () -> paymentManager.refund("BK-4099"));

        // checks the exact catch(AirlineException | InvalidInputException) pattern used by UiErrors
        String caughtChecked = runWithUnifiedCatch(() -> paymentManager.refund("BK-4099"));
        assertTrue(caughtChecked.contains("BK-4099"));

        String caughtUnchecked = runWithUnifiedCatch(() -> PricingService.round2(Double.NaN));
        assertEquals("Monetary value must be a valid number.", caughtUnchecked);
    }

    @FunctionalInterface
    private interface ThrowingAction {
        void execute() throws AirlineException;
    }

    // mirrors UiErrors.run catch block without needing JavaFX Alert toolkit in headless junit
    private static String runWithUnifiedCatch(ThrowingAction action) {
        try {
            action.execute();
            return null;
        } catch (AirlineException | InvalidInputException e) {
            return e.getMessage();
        }
    }
}
