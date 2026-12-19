package airline.payment;

import airline.exceptions.InvalidInputException;
import airline.exceptions.PaymentFailedException;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentTest {

    private static Passenger samplePassenger() {
        return new RegularPassenger(
                "PS-2010", "Sara Ali", "sara@airline.com", "+201099887766",
                Person.hashPassword("pass123"), "EG654321", "Egyptian", 300.0);
    }

    @Test
    void creationConstructor_generatesPmIdAndPendingDefaults() {
        Passenger payer = samplePassenger();
        Payment p1 = new CashPayment(payer);
        Payment p2 = new CashPayment(payer);

        assertTrue(p1.getPaymentId().startsWith("PM-"));
        assertTrue(p2.getPaymentId().startsWith("PM-"));
        assertNotEquals(p1.getPaymentId(), p2.getPaymentId());
        assertNull(p1.getBookingId());
        assertEquals(0.0, p1.getAmount(), 0.0001);
        assertEquals(PaymentStatus.PENDING, p1.getStatus());
        assertSame(payer, p1.getPayer());
    }

    @Test
    void constructors_rejectInvalidArguments() {
        Passenger payer = samplePassenger();

        assertThrows(InvalidInputException.class, () -> new CashPayment(null));
        assertThrows(InvalidInputException.class,
                () -> new CashPayment("  ", "BK-4001", 100.0, PaymentStatus.COMPLETED, payer));
        assertThrows(InvalidInputException.class,
                () -> new CashPayment("PM-5001", "BK-4001", 100.0, null, payer));
        assertThrows(InvalidInputException.class,
                () -> new CashPayment("PM-5001", "BK-4001", 100.0, PaymentStatus.COMPLETED, null));
        assertThrows(InvalidInputException.class,
                () -> new CashPayment("PM-5001", "BK-4001", -5.0, PaymentStatus.COMPLETED, payer));
        assertThrows(InvalidInputException.class,
                () -> new CashPayment("PM-5001", "BK-4001", Double.NaN, PaymentStatus.COMPLETED, payer));
    }

    @Test
    void setters_validateAndRoundValues() {
        Payment payment = new CashPayment(samplePassenger());

        payment.setBookingId("  BK-4005  ");
        payment.setAmount(199.996);

        assertEquals("BK-4005", payment.getBookingId());
        assertEquals(200.00, payment.getAmount(), 0.0001);

        assertThrows(InvalidInputException.class, () -> payment.setBookingId(null));
        assertThrows(InvalidInputException.class, () -> payment.setBookingId("   "));
        assertThrows(InvalidInputException.class, () -> payment.setAmount(-1.0));
        assertThrows(InvalidInputException.class, () -> payment.setAmount(Double.POSITIVE_INFINITY));
    }

    @Test
    void equalsAndHashCode_dependOnlyOnPaymentId() {
        Passenger payer = samplePassenger();
        Payment p1 = new CashPayment("PM-5100", "BK-4001", 100.0, PaymentStatus.COMPLETED, payer);
        Payment p2 = new WalletPayment("PM-5100", "BK-4002", 250.0, PaymentStatus.REFUNDED, payer);
        Payment p3 = new CashPayment("PM-5101", "BK-4001", 100.0, PaymentStatus.COMPLETED, payer);

        assertEquals(p1, p2);
        assertEquals(p1.hashCode(), p2.hashCode());
        assertNotEquals(p1, p3);
        assertNotEquals(p1, null);
        assertNotEquals(p1, "PM-5100");
    }

    @Test
    void toStringAndDisplayInfo_includeKeyPaymentDetails() {
        Passenger payer = samplePassenger();
        Payment payment = new CashPayment("PM-5150", "BK-4050", 345.67, PaymentStatus.COMPLETED, payer);

        String summary = payment.toString();
        assertTrue(summary.contains("CASH"));
        assertTrue(summary.contains("PM-5150"));
        assertTrue(summary.contains("BK-4050"));
        assertTrue(summary.contains("345.67"));
        assertTrue(summary.contains("COMPLETED"));

        PrintStream originalOut = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(captured));
            payment.displayInfo();
        } finally {
            System.setOut(originalOut);
        }

        String printed = captured.toString();
        assertTrue(printed.contains("PM-5150"));
        assertTrue(printed.contains("Sara Ali"));
        assertTrue(printed.contains("345.67"));
    }

    @Test
    void refund_rejectsAmountGreaterThanPaidOrNonCompletedStatus() throws PaymentFailedException {
        Payment payment = new CashPayment(samplePassenger());

        assertThrows(PaymentFailedException.class, () -> payment.refund(50.0));

        payment.processPayment(100.0);
        assertThrows(PaymentFailedException.class, () -> payment.refund(0.0));
        assertThrows(PaymentFailedException.class, () -> payment.refund(-10.0));
        assertThrows(PaymentFailedException.class, () -> payment.refund(100.01));
        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
    }
}
