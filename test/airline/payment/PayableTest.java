package airline.payment;

import airline.exceptions.PaymentFailedException;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PayableTest {

    private static Passenger samplePassenger(double walletBalance) {
        return new RegularPassenger(
                "PS-2001", "Omar Hassan", "omar@airline.com", "+201012345678",
                Person.hashPassword("secret123"), "EG123456", "Egyptian", walletBalance);
    }

    private static String futureExpiry() {
        return YearMonth.now().plusYears(2).format(DateTimeFormatter.ofPattern("MM/yy"));
    }

    // checks polymorphism by running all three concrete payment classes through the Payable interface
    @Test
    void processAndRefund_workPolymorphicallyAcrossAllPaymentTypes() throws PaymentFailedException {
        Passenger passenger = samplePassenger(500.0);
        List<Payable> methods = List.of(
                new CreditCardPayment(passenger, "4242424242424242", futureExpiry()),
                new CashPayment(passenger),
                new WalletPayment(passenger));

        for (Payable method : methods) {
            assertTrue(method.processPayment(120.50));
            Payment payment = (Payment) method;
            assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
            assertEquals(120.50, payment.getAmount(), 0.0001);

            method.refund(120.50);
            assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        }

        // wallet got charged 120.50 and then refunded 120.50 so balance should be back to 500
        assertEquals(500.0, passenger.getWalletBalance(), 0.0001);
    }
}
