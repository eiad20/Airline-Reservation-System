package airline.payment;

import airline.booking.Booking;
import airline.booking.BookingStatus;
import airline.booking.BusinessSeat;
import airline.exceptions.InvalidInputException;
import airline.exceptions.PaymentFailedException;
import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.Flight;
import airline.flights.InternationalFlight;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.VIPPassenger;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InvoiceTest {

    private static Booking sampleBooking() {
        Aircraft aircraft = new Aircraft("Boeing 787", 240, 9);
        Airline airline = new Airline("Emirates", "EK");
        Flight flight = new InternationalFlight(
                "FL-1010", "CAI", "DXB",
                LocalDateTime.of(2027, 4, 1, 10, 0),
                LocalDateTime.of(2027, 4, 1, 14, 0),
                400.0, aircraft, airline, false, 50.0);
        Passenger passenger = new VIPPassenger(
                "PS-2050", "Youssef Adel", "youssef@airline.com", "+201033445566",
                Person.hashPassword("secret123"), "EG776655", "Egyptian", 2000.0, 30);
        return new Booking(
                "BK-4050", passenger, flight, new BusinessSeat("4A"),
                BookingStatus.CONFIRMED, LocalDateTime.of(2027, 3, 20, 12, 0));
    }

    @Test
    void invoice_computesBreakdownAndFormatsReceiptWithMaskedCard() throws PaymentFailedException {
        Booking booking = sampleBooking();
        PricingService pricing = new PricingService();
        String expiry = YearMonth.now().plusYears(2).format(DateTimeFormatter.ofPattern("MM/yy"));
        CreditCardPayment payment = new CreditCardPayment(
                booking.getPassenger(), "4242424242424242", expiry);
        payment.setBookingId(booking.getBookingId());
        double expectedTotal = pricing.calculateFinalPrice(
                booking.getFlight(), booking.getSeat(), booking.getPassenger());
        payment.processPayment(expectedTotal);

        LocalDateTime issued = LocalDateTime.of(2027, 3, 20, 12, 5);
        Invoice invoice = new Invoice(booking, payment, pricing, issued);

        // flight price = 450, seat x2 = 900, 20% vip discount = 180, fee = 25, total = 745
        assertEquals(450.00, invoice.getBaseFlightPrice(), 0.0001);
        assertEquals(2.0, invoice.getSeatMultiplier(), 0.0001);
        assertEquals(900.00, invoice.getSubtotalBeforeDiscount(), 0.0001);
        assertEquals(0.20, invoice.getDiscountRate(), 0.0001);
        assertEquals(180.00, invoice.getDiscountAmount(), 0.0001);
        assertEquals(25.00, invoice.getServiceFee(), 0.0001);
        assertEquals(745.00, invoice.getTotalAmount(), 0.0001);
        assertEquals(issued, invoice.getIssuedAt());

        String receipt = invoice.formatReceipt();
        assertTrue(receipt.contains("BK-4050"));
        assertTrue(receipt.contains(payment.getPaymentId()));
        assertTrue(receipt.contains("****-****-****-4242"));
        assertFalse(receipt.contains("4242424242424242"));
        assertTrue(receipt.contains("CAI -> DXB"));
        assertTrue(receipt.contains("745.00"));
        assertTrue(invoice.toString().contains("BK-4050"));
        assertTrue(invoice.toString().contains("745.00"));

        PrintStream originalOut = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(out));
            invoice.displayInfo();
        } finally {
            System.setOut(originalOut);
        }
        assertTrue(out.toString().contains("AIRLINE INVOICE"));
    }

    @Test
    void invoice_rejectsNullOrMismatchedBookingPayment() {
        Booking booking = sampleBooking();
        Payment payment = new CashPayment(booking.getPassenger());
        payment.setBookingId("BK-9999");

        assertThrows(InvalidInputException.class, () -> new Invoice(null, payment));
        assertThrows(InvalidInputException.class, () -> new Invoice(booking, null));
        assertThrows(InvalidInputException.class, () -> new Invoice(booking, payment));
    }

    @Test
    void equalsAndHashCode_matchSameBookingAndPayment() {
        Booking booking = sampleBooking();
        Payment payment = new CashPayment(booking.getPassenger());
        payment.setBookingId(booking.getBookingId());

        Invoice i1 = new Invoice(booking, payment);
        Invoice i2 = new Invoice(booking, payment);

        assertEquals(i1, i2);
        assertEquals(i1.hashCode(), i2.hashCode());
    }
}
