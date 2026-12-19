package airline.payment;

import airline.exceptions.PaymentFailedException;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CashPaymentTest {

    private static Passenger samplePassenger() {
        return new RegularPassenger(
                "PS-2030", "Mona Adel", "mona@airline.com", "+201055667788",
                Person.hashPassword("secret123"), "EG112233", "Egyptian", 100.0);
    }

    @Test
    void processPayment_validAmount_completesWithoutTouchingWallet() throws PaymentFailedException {
        Passenger payer = samplePassenger();
        CashPayment payment = new CashPayment(payer);

        assertEquals("CASH", payment.getPaymentType());
        assertTrue(payment.processPayment(275.40));
        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        assertEquals(275.40, payment.getAmount(), 0.0001);
        assertEquals(100.0, payer.getWalletBalance(), 0.0001);
    }

    @Test
    void processPayment_nonPositiveAmount_failsAndSetsFailedStatus() {
        CashPayment payment = new CashPayment(samplePassenger());

        assertThrows(PaymentFailedException.class, () -> payment.processPayment(0.0));
        assertEquals(PaymentStatus.FAILED, payment.getStatus());

        assertThrows(PaymentFailedException.class, () -> payment.processPayment(-50.0));
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
    }

    @Test
    void processPayment_alreadyCompleted_throwsPaymentFailedException() throws PaymentFailedException {
        CashPayment payment = new CashPayment(samplePassenger());
        payment.processPayment(150.0);

        assertThrows(PaymentFailedException.class, () -> payment.processPayment(150.0));
        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
    }

    @Test
    void refund_completedCashPayment_marksRefundedAndBlocksRepeat() throws PaymentFailedException {
        Passenger payer = samplePassenger();
        CashPayment payment = new CashPayment(payer);
        payment.processPayment(180.0);

        payment.refund(180.0);

        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertEquals(100.0, payer.getWalletBalance(), 0.0001);
        assertThrows(PaymentFailedException.class, () -> payment.refund(180.0));
    }

    @Test
    void fullArgsConstructor_restoresFieldsDirectly() {
        Passenger payer = samplePassenger();
        CashPayment restored = new CashPayment(
                "PM-5300", "BK-4200", 99.95, PaymentStatus.REFUNDED, payer);

        assertEquals("PM-5300", restored.getPaymentId());
        assertEquals("BK-4200", restored.getBookingId());
        assertEquals(99.95, restored.getAmount(), 0.0001);
        assertEquals(PaymentStatus.REFUNDED, restored.getStatus());
        assertSame(payer, restored.getPayer());
    }
}
