package airline.payment;

import airline.exceptions.InvalidInputException;
import airline.exceptions.PaymentFailedException;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CreditCardPaymentTest {

    private static final DateTimeFormatter EXPIRY_FMT = DateTimeFormatter.ofPattern("MM/yy");

    private static Passenger samplePassenger() {
        return new RegularPassenger(
                "PS-2020", "Karim Nabil", "karim@airline.com", "+201011223344",
                Person.hashPassword("secret123"), "EG998877", "Egyptian", 0.0);
    }

    private static String futureExpiry() {
        return YearMonth.now().plusYears(2).format(EXPIRY_FMT);
    }

    private static String pastExpiry() {
        return YearMonth.now().minusMonths(2).format(EXPIRY_FMT);
    }

    @Test
    void processPayment_validCardAndFutureExpiry_completesAndMasksCard() throws PaymentFailedException {
        CreditCardPayment payment = new CreditCardPayment(
                samplePassenger(), "4242-4242-4242-4242", futureExpiry());

        assertEquals("CARD", payment.getPaymentType());
        assertEquals("****-****-****-4242", payment.getMaskedCardNumber());
        assertTrue(payment.processPayment(450.256));
        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        assertEquals(450.26, payment.getAmount(), 0.0001);
        assertTrue(payment.toString().contains("****-****-****-4242"));
        assertFalse(payment.toString().contains("4242-4242-4242-4242"));
    }

    // checks the contract v2.1 rule that Validator InvalidInputException becomes PaymentFailedException with the same message
    @Test
    void processPayment_invalidCardNumber_convertsValidatorErrorToPaymentFailedException() {
        CreditCardPayment payment = new CreditCardPayment(
                samplePassenger(), "4242424242424241", futureExpiry());

        PaymentFailedException ex = assertThrows(
                PaymentFailedException.class, () -> payment.processPayment(200.0));

        assertEquals("Invalid card number.", ex.getMessage());
        assertInstanceOf(InvalidInputException.class, ex.getCause());
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
    }

    @Test
    void processPayment_expiredCard_convertsValidatorErrorToPaymentFailedException() {
        CreditCardPayment payment = new CreditCardPayment(
                samplePassenger(), "4242424242424242", pastExpiry());

        PaymentFailedException ex = assertThrows(
                PaymentFailedException.class, () -> payment.processPayment(200.0));

        assertEquals("Card is expired.", ex.getMessage());
        assertInstanceOf(InvalidInputException.class, ex.getCause());
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
    }

    @Test
    void processPayment_badExpiryFormatOrBlankCard_throwsPaymentFailedException() {
        CreditCardPayment badExpiry = new CreditCardPayment(
                samplePassenger(), "4242424242424242", "2029-12");
        PaymentFailedException ex1 = assertThrows(
                PaymentFailedException.class, () -> badExpiry.processPayment(100.0));
        assertEquals("Expiry date must be in MM/YY format.", ex1.getMessage());
        assertEquals(PaymentStatus.FAILED, badExpiry.getStatus());

        CreditCardPayment blankCard = new CreditCardPayment(samplePassenger(), "", futureExpiry());
        PaymentFailedException ex2 = assertThrows(
                PaymentFailedException.class, () -> blankCard.processPayment(100.0));
        assertEquals("Card number is required.", ex2.getMessage());
        assertEquals(PaymentStatus.FAILED, blankCard.getStatus());
    }

    @Test
    void refund_completedCardPayment_transitionsToRefundedAndBlocksSecondRefund() throws PaymentFailedException {
        CreditCardPayment payment = new CreditCardPayment(
                samplePassenger(), "5555555555554444", futureExpiry());

        payment.processPayment(310.0);
        payment.refund(310.0);

        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertThrows(PaymentFailedException.class, () -> payment.refund(310.0));
        assertThrows(PaymentFailedException.class, () -> payment.processPayment(310.0));
    }

    @Test
    void fullArgsConstructor_restoresHistoricalPaymentWithoutValidatingExpiry() {
        CreditCardPayment restored = new CreditCardPayment(
                "PM-5200", "BK-4100", 620.0, PaymentStatus.COMPLETED,
                samplePassenger(), "4242424242424242", "01/20");

        assertEquals("PM-5200", restored.getPaymentId());
        assertEquals("BK-4100", restored.getBookingId());
        assertEquals(620.0, restored.getAmount(), 0.0001);
        assertEquals(PaymentStatus.COMPLETED, restored.getStatus());
        assertEquals("4242424242424242", restored.getCardNumber());
        assertEquals("01/20", restored.getExpiry());
    }
}
