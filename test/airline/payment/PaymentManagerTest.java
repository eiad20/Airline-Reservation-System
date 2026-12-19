package airline.payment;

import airline.booking.Booking;
import airline.booking.BookingStatus;
import airline.booking.BusinessSeat;
import airline.booking.EconomySeat;
import airline.exceptions.InsufficientFundsException;
import airline.exceptions.InvalidInputException;
import airline.exceptions.PaymentFailedException;
import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.DomesticFlight;
import airline.flights.Flight;
import airline.users.FrequentFlyer;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentManagerTest {

    private static final Aircraft AIRCRAFT = new Aircraft("Airbus A320", 150, 6);
    private static final Airline AIRLINE = new Airline("EgyptAir", "MS");
    private static final LocalDateTime DEP = LocalDateTime.of(2027, 5, 1, 8, 0);
    private static final LocalDateTime ARR = LocalDateTime.of(2027, 5, 1, 10, 0);

    private static Flight domesticFlight(String id, double basePrice) {
        return new DomesticFlight(id, "CAI", "LXR", DEP, ARR, basePrice, AIRCRAFT, AIRLINE);
    }

    private static Passenger regularPassenger(String id, double wallet) {
        return new RegularPassenger(
                id, "Regular User", id.toLowerCase() + "@airline.com", "+201012345678",
                Person.hashPassword("secret123"), "EG123456", "Egyptian", wallet);
    }

    private static Passenger frequentPassenger(String id, double wallet) {
        return new FrequentFlyer(
                id, "Frequent User", id.toLowerCase() + "@airline.com", "+201087654321",
                Person.hashPassword("secret123"), "EG654321", "Egyptian", wallet, 5000);
    }

    private static String futureExpiry() {
        return YearMonth.now().plusYears(2).format(DateTimeFormatter.ofPattern("MM/yy"));
    }

    @Test
    void pay_walletAndCardAndCash_calculatesPriceSetsFieldsAndStoresPayment() throws PaymentFailedException {
        PaymentManager manager = new PaymentManager();
        Passenger p1 = regularPassenger("PS-2101", 300.0);
        Passenger p2 = frequentPassenger("PS-2102", 0.0);

        Booking b1 = new Booking("BK-4101", p1, domesticFlight("FL-1101", 200.0),
                new EconomySeat("10A"), BookingStatus.PENDING, DEP.minusDays(2));
        Booking b2 = new Booking("BK-4102", p2, domesticFlight("FL-1102", 200.0),
                new BusinessSeat("4A"), BookingStatus.PENDING, DEP.minusDays(2));
        Booking b3 = new Booking("BK-4103", p1, domesticFlight("FL-1103", 100.0),
                new EconomySeat("11B"), BookingStatus.PENDING, DEP.minusDays(1));

        // b1: 200 * 1.0 * 1.0 + 25 = 225.00 via wallet
        Payment walletResult = manager.pay(b1, new WalletPayment(p1));
        assertEquals("BK-4101", walletResult.getBookingId());
        assertEquals(225.00, walletResult.getAmount(), 0.0001);
        assertEquals(PaymentStatus.COMPLETED, walletResult.getStatus());
        assertEquals(75.00, p1.getWalletBalance(), 0.0001);

        // b2: 200 * 2.0 * 0.90 + 25 = 385.00 via card
        Payment cardResult = manager.pay(b2, new CreditCardPayment(p2, "4242424242424242", futureExpiry()));
        assertEquals("BK-4102", cardResult.getBookingId());
        assertEquals(385.00, cardResult.getAmount(), 0.0001);
        assertEquals(PaymentStatus.COMPLETED, cardResult.getStatus());

        // b3: 100 * 1.0 * 1.0 + 25 = 125.00 via cash
        Payment cashResult = manager.pay(b3, new CashPayment(p1));
        assertEquals(125.00, cashResult.getAmount(), 0.0001);
        assertEquals(PaymentStatus.COMPLETED, cashResult.getStatus());

        assertEquals(3, manager.getAllPayments().size());
        assertEquals(2, manager.getHistory("ps-2101").size());
        assertEquals(1, manager.getHistory("PS-2102").size());
    }

    // failed payment should not be saved in the manager so the user can retry with another method
    @Test
    void pay_failedAttemptNotStoredAndAllowsRetryOnSameBooking() throws PaymentFailedException {
        PaymentManager manager = new PaymentManager();
        Passenger payer = regularPassenger("PS-2110", 50.0);
        Booking booking = new Booking("BK-4110", payer, domesticFlight("FL-1110", 200.0),
                new EconomySeat("12C"), BookingStatus.PENDING, DEP.minusDays(1));

        WalletPayment lowWallet = new WalletPayment(payer);
        assertThrows(InsufficientFundsException.class, () -> manager.pay(booking, lowWallet));
        assertEquals(PaymentStatus.FAILED, lowWallet.getStatus());
        assertTrue(manager.getAllPayments().isEmpty());

        CreditCardPayment badCard = new CreditCardPayment(payer, "1234567890123456", futureExpiry());
        assertThrows(PaymentFailedException.class, () -> manager.pay(booking, badCard));
        assertEquals(PaymentStatus.FAILED, badCard.getStatus());
        assertTrue(manager.getAllPayments().isEmpty());

        // now paying the same booking with a valid card should succeed cleanly
        Payment ok = manager.pay(booking, new CreditCardPayment(payer, "4242424242424242", futureExpiry()));
        assertEquals(PaymentStatus.COMPLETED, ok.getStatus());
        assertEquals(1, manager.getAllPayments().size());

        // trying to pay the already completed booking again must fail
        assertThrows(PaymentFailedException.class, () -> manager.pay(booking, new CashPayment(payer)));
    }

    @Test
    void refund_restoresWalletMarksRefundedAndRejectsMissingOrDuplicateRefund() throws PaymentFailedException {
        PaymentManager manager = new PaymentManager();
        Passenger payer = regularPassenger("PS-2120", 400.0);
        Booking booking = new Booking("BK-4120", payer, domesticFlight("FL-1120", 175.0),
                new EconomySeat("14D"), BookingStatus.PENDING, DEP.minusDays(1));

        // 175 + 25 = 200
        Payment paid = manager.pay(booking, new WalletPayment(payer));
        assertEquals(200.00, payer.getWalletBalance(), 0.0001);

        manager.refund("bk-4120");
        assertEquals(PaymentStatus.REFUNDED, paid.getStatus());
        assertEquals(400.00, payer.getWalletBalance(), 0.0001);

        assertThrows(PaymentFailedException.class, () -> manager.refund("BK-4120"));
        assertThrows(PaymentFailedException.class, () -> manager.refund("BK-9999"));
        assertThrows(InvalidInputException.class, () -> manager.refund("  "));
    }

    @Test
    void historyAllPaymentsAndFindByBooking_returnCopiesAndNeverNull() throws PaymentFailedException {
        PaymentManager manager = new PaymentManager();
        Passenger payer = regularPassenger("PS-2130", 500.0);
        Booking booking = new Booking("BK-4130", payer, domesticFlight("FL-1130", 100.0),
                new EconomySeat("15A"), BookingStatus.PENDING, DEP.minusDays(1));

        Payment payment = manager.pay(booking, new CashPayment(payer));

        List<Payment> all = manager.getAllPayments();
        all.clear();
        assertEquals(1, manager.getAllPayments().size());

        List<Payment> history = manager.getHistory("PS-2130");
        history.clear();
        assertEquals(1, manager.getHistory("PS-2130").size());

        assertTrue(manager.getHistory("PS-UNKNOWN").isEmpty());
        assertTrue(manager.getHistory(null).isEmpty());
        assertSame(payment, manager.findByBookingId("BK-4130"));
        assertThrows(PaymentFailedException.class, () -> manager.findByBookingId("BK-MISSING"));
    }

    @Test
    void generateInvoiceAndRestorePayment_followContractRules() throws PaymentFailedException {
        PaymentManager manager = new PaymentManager();
        Passenger payer = regularPassenger("PS-2140", 300.0);
        Booking booking = new Booking("BK-4140", payer, domesticFlight("FL-1140", 200.0),
                new EconomySeat("16A"), BookingStatus.CONFIRMED, DEP.minusDays(1));

        WalletPayment restored = new WalletPayment(
                "PM-5900", "BK-4140", 225.00, PaymentStatus.COMPLETED, payer);
        manager.restorePayment(restored);

        // restore must not withdraw from wallet again
        assertEquals(300.00, payer.getWalletBalance(), 0.0001);
        assertEquals(1, manager.getAllPayments().size());

        Invoice invoice = manager.generateInvoice(booking, restored);
        assertEquals("BK-4140", invoice.getBooking().getBookingId());
        assertEquals("PM-5900", invoice.getPayment().getPaymentId());
        assertEquals(225.00, invoice.getTotalAmount(), 0.0001);

        assertThrows(InvalidInputException.class, () -> manager.restorePayment(null));
        assertThrows(InvalidInputException.class, () -> manager.pay(null, new CashPayment(payer)));
        assertThrows(InvalidInputException.class, () -> manager.pay(booking, null));
    }
}
