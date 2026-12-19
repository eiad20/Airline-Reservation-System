package airline.ui;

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
import airline.payment.CashPayment;
import airline.payment.CreditCardPayment;
import airline.payment.Invoice;
import airline.payment.Payment;
import airline.payment.PaymentManager;
import airline.payment.PaymentStatus;
import airline.payment.WalletPayment;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import airline.users.VIPPassenger;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentPanelTest {

    private static final Aircraft AIRCRAFT = new Aircraft("Airbus A320", 180, 6);
    private static final Airline AIRLINE = new Airline("EgyptAir", "MS");
    private static final LocalDateTime DEP = LocalDateTime.of(2027, 7, 10, 11, 0);
    private static final LocalDateTime ARR = LocalDateTime.of(2027, 7, 10, 13, 30);

    private static Passenger vipPassenger(double wallet) {
        return new VIPPassenger(
                "PS-2501", "Salma Tarek", "salma@airline.com", "+201012345678",
                Person.hashPassword("pass123"), "EG554433", "Egyptian", wallet, 30);
    }

    private static Passenger regularPassenger(double wallet) {
        return new RegularPassenger(
                "PS-2502", "Hossam Adel", "hossam@airline.com", "+201099887766",
                Person.hashPassword("pass123"), "EG112299", "Egyptian", wallet);
    }

    private static Flight sampleFlight(String id, double basePrice) {
        return new DomesticFlight(id, "CAI", "SSH", DEP, ARR, basePrice, AIRCRAFT, AIRLINE);
    }

    private static String futureExpiry() {
        return YearMonth.now().plusYears(2).format(DateTimeFormatter.ofPattern("MM/yy"));
    }

    @Test
    void buildPaymentMethod_returnsMatchingConcreteSubclassAndRejectsInvalidInput() {
        Passenger payer = regularPassenger(100.0);

        Payment card = PaymentPanel.buildPaymentMethod(payer, "card", "4242424242424242", futureExpiry());
        Payment wallet = PaymentPanel.buildPaymentMethod(payer, "WALLET", null, null);
        Payment cash = PaymentPanel.buildPaymentMethod(payer, "Cash", null, null);

        assertInstanceOf(CreditCardPayment.class, card);
        assertInstanceOf(WalletPayment.class, wallet);
        assertInstanceOf(CashPayment.class, cash);

        assertThrows(InvalidInputException.class,
                () -> PaymentPanel.buildPaymentMethod(null, "CASH", null, null));
        assertThrows(InvalidInputException.class,
                () -> PaymentPanel.buildPaymentMethod(payer, "CRYPTO", null, null));
        assertThrows(InvalidInputException.class,
                () -> PaymentPanel.buildPaymentMethod(payer, " ", null, null));
    }

    @Test
    void executePayment_cardWalletAndCash_succeedAndGenerateInvoices() throws PaymentFailedException {
        PaymentManager manager = new PaymentManager();
        Passenger vip = vipPassenger(1000.0);
        Passenger regular = regularPassenger(50.0);

        // vip business: 200 * 2.0 * 0.80 + 25 = 345.00
        Booking b1 = new Booking("BK-4501", vip, sampleFlight("FL-1501", 200.0),
                new BusinessSeat("4A"), BookingStatus.PENDING, DEP.minusDays(2));
        Invoice walletInvoice = PaymentPanel.executePayment(manager, b1, PaymentPanel.METHOD_WALLET, null, null);
        assertEquals(345.00, walletInvoice.getTotalAmount(), 0.0001);
        assertEquals(655.00, vip.getWalletBalance(), 0.0001);
        assertEquals(PaymentStatus.COMPLETED, walletInvoice.getPayment().getStatus());

        // regular economy: 150 * 1.0 * 1.0 + 25 = 175.00
        Booking b2 = new Booking("BK-4502", regular, sampleFlight("FL-1502", 150.0),
                new EconomySeat("12B"), BookingStatus.PENDING, DEP.minusDays(2));
        Invoice cardInvoice = PaymentPanel.executePayment(
                manager, b2, PaymentPanel.METHOD_CARD, "4242-4242-4242-4242", futureExpiry());
        assertEquals(175.00, cardInvoice.getTotalAmount(), 0.0001);
        assertTrue(cardInvoice.formatReceipt().contains("****-****-****-4242"));

        Booking b3 = new Booking("BK-4503", regular, sampleFlight("FL-1503", 100.0),
                new EconomySeat("15C"), BookingStatus.PENDING, DEP.minusDays(1));
        Invoice cashInvoice = PaymentPanel.executePayment(manager, b3, PaymentPanel.METHOD_CASH, null, null);
        assertEquals(125.00, cashInvoice.getTotalAmount(), 0.0001);
        assertEquals("CASH", cashInvoice.getPayment().getPaymentType());
    }

    @Test
    void executePayment_propagatesPaymentAndInputFailures() {
        PaymentManager manager = new PaymentManager();
        Passenger lowBalance = regularPassenger(20.0);
        Booking booking = new Booking("BK-4510", lowBalance, sampleFlight("FL-1510", 200.0),
                new EconomySeat("10A"), BookingStatus.PENDING, DEP.minusDays(1));

        assertThrows(InsufficientFundsException.class,
                () -> PaymentPanel.executePayment(manager, booking, PaymentPanel.METHOD_WALLET, null, null));

        assertThrows(PaymentFailedException.class,
                () -> PaymentPanel.executePayment(manager, booking, PaymentPanel.METHOD_CARD, "4242424242424241", futureExpiry()));

        assertThrows(InvalidInputException.class,
                () -> PaymentPanel.executePayment(null, booking, PaymentPanel.METHOD_CASH, null, null));
        assertThrows(InvalidInputException.class,
                () -> PaymentPanel.executePayment(manager, null, PaymentPanel.METHOD_CASH, null, null));
    }

    @Test
    void cardPreviewHelpers_formatDetectNetworksAndSpotGoldenTestCards() {
        assertEquals("VISA", PaymentPanel.detectCardNetwork("4242-4242-4242-4242"));
        assertEquals("MASTERCARD", PaymentPanel.detectCardNetwork("5555 5555 5555 4444"));
        assertEquals("AMEX", PaymentPanel.detectCardNetwork("378282246310005"));
        assertEquals("SKY CARD", PaymentPanel.detectCardNetwork(""));

        assertEquals("4242  42••  ••••  ••••", PaymentPanel.formatCardPreview("4242-42"));
        assertEquals("••••  ••••  ••••  ••••", PaymentPanel.formatCardPreview(null));

        assertTrue(PaymentPanel.isGoldenTestCard("4242-4242-4242-4242"));
        assertTrue(PaymentPanel.isGoldenTestCard("5555 5555 5555 4444"));
        assertFalse(PaymentPanel.isGoldenTestCard("4111111111111111"));
        assertFalse(PaymentPanel.isGoldenTestCard(null));

        assertEquals("VISA", PaymentPanel.resolveDisplayedCardBrand("4242", "MASTERCARD"));
        assertEquals("MASTERCARD", PaymentPanel.resolveDisplayedCardBrand("5555", "VISA"));
        assertEquals("MASTERCARD", PaymentPanel.resolveDisplayedCardBrand("", "MASTERCARD"));
        assertEquals("VISA", PaymentPanel.resolveDisplayedCardBrand("", "VISA"));
    }

    @Test
    void checkoutStages_increaseProgressMonotonicallyFromZeroToOne() {
        PaymentPanel.CheckoutStage[] stages = PaymentPanel.CheckoutStage.values();
        assertEquals(4, stages.length);
        assertEquals(0.0, stages[0].getProgress(), 0.0001);
        assertEquals(1.0, stages[stages.length - 1].getProgress(), 0.0001);
        for (int i = 1; i < stages.length; i++) {
            assertTrue(stages[i].getProgress() > stages[i - 1].getProgress());
            assertEquals(i, stages[i].getIndex());
        }
    }
}
