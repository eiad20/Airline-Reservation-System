package airline.payment;

import airline.exceptions.InsufficientFundsException;
import airline.exceptions.PaymentFailedException;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.VIPPassenger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WalletPaymentTest {

    private static Passenger samplePassenger(double walletBalance) {
        return new VIPPassenger(
                "PS-2040", "Tarek Samir", "tarek@airline.com", "+201077889900",
                Person.hashPassword("secret123"), "EG445566", "Egyptian", walletBalance, 25);
    }

    @Test
    void processPayment_sufficientWalletBalance_withdrawsAndCompletes() throws PaymentFailedException {
        Passenger payer = samplePassenger(500.0);
        WalletPayment payment = new WalletPayment(payer);

        assertEquals("WALLET", payment.getPaymentType());
        assertTrue(payment.processPayment(175.25));
        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        assertEquals(175.25, payment.getAmount(), 0.0001);
        assertEquals(324.75, payer.getWalletBalance(), 0.0001);
    }

    @Test
    void processPayment_exactFloatingPointBalance_succeedsCleanly() throws PaymentFailedException {
        Passenger payer = samplePassenger(0.0);
        payer.deposit(0.1);
        payer.deposit(0.2);

        WalletPayment payment = new WalletPayment(payer);
        assertTrue(payment.processPayment(0.30));
        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        assertEquals(0.0, payer.getWalletBalance(), 0.0001);
    }

    @Test
    void processPayment_insufficientFunds_rethrowsInsufficientFundsAndMarksFailed() {
        Passenger payer = samplePassenger(80.0);
        WalletPayment payment = new WalletPayment(payer);

        InsufficientFundsException ex = assertThrows(
                InsufficientFundsException.class, () -> payment.processPayment(120.50));

        assertTrue(ex instanceof PaymentFailedException);
        assertEquals(80.0, ex.getBalance(), 0.0001);
        assertEquals(120.50, ex.getAmount(), 0.0001);
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertEquals(80.0, payer.getWalletBalance(), 0.0001);
    }

    @Test
    void processPayment_nonPositiveAmount_throwsPaymentFailedAndLeavesWalletUntouched() {
        Passenger payer = samplePassenger(200.0);
        WalletPayment payment = new WalletPayment(payer);

        assertThrows(PaymentFailedException.class, () -> payment.processPayment(0.0));
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertEquals(200.0, payer.getWalletBalance(), 0.0001);
    }

    @Test
    void refund_completedWalletPayment_depositsBackIntoWalletOnce() throws PaymentFailedException {
        Passenger payer = samplePassenger(400.0);
        WalletPayment payment = new WalletPayment(payer);

        payment.processPayment(150.0);
        assertEquals(250.0, payer.getWalletBalance(), 0.0001);

        payment.refund(150.0);
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertEquals(400.0, payer.getWalletBalance(), 0.0001);

        // second refund must fail so the passenger wallet is never credited twice
        assertThrows(PaymentFailedException.class, () -> payment.refund(150.0));
        assertEquals(400.0, payer.getWalletBalance(), 0.0001);
    }

    @Test
    void fullArgsConstructor_restoresWithoutModifyingWalletBalance() {
        Passenger payer = samplePassenger(350.0);
        WalletPayment restored = new WalletPayment(
                "PM-5400", "BK-4300", 120.0, PaymentStatus.COMPLETED, payer);

        assertEquals("PM-5400", restored.getPaymentId());
        assertEquals("BK-4300", restored.getBookingId());
        assertEquals(120.0, restored.getAmount(), 0.0001);
        assertEquals(PaymentStatus.COMPLETED, restored.getStatus());
        assertEquals(350.0, payer.getWalletBalance(), 0.0001);
    }
}
