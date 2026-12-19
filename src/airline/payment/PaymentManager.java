package airline.payment;

import airline.booking.Booking;
import airline.exceptions.InvalidInputException;
import airline.exceptions.PaymentFailedException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

public class PaymentManager {
    private final HashMap<String, Payment> payments;
    private final PricingService pricingService;

    public PaymentManager() {
        this(new PricingService());
    }

    public PaymentManager(PricingService pricingService) {
        if (pricingService == null) {
            throw new InvalidInputException("PricingService cannot be null.");
        }
        this.payments = new HashMap<>();
        this.pricingService = pricingService;
    }

    public PricingService getPricingService() {
        return pricingService;
    }

    // follows contract v2.1 flow: calculate final price -> set bookingId and amount -> process -> store -> return
    public Payment pay(Booking booking, Payment method) throws PaymentFailedException {
        if (booking == null) {
            throw new InvalidInputException("Booking cannot be null.");
        }
        if (method == null) {
            throw new InvalidInputException("Payment method cannot be null.");
        }
        if (booking.getBookingId() == null || booking.getBookingId().isBlank()) {
            throw new InvalidInputException("Booking ID cannot be empty.");
        }
        if (booking.getFlight() == null || booking.getSeat() == null || booking.getPassenger() == null) {
            throw new InvalidInputException("Booking must include flight, seat, and passenger.");
        }

        // block paying the same booking twice if a completed payment is already stored for it
        Payment existing = findPaymentForBooking(booking.getBookingId(), PaymentStatus.COMPLETED);
        if (existing != null) {
            throw new PaymentFailedException("Booking " + booking.getBookingId() + " has already been paid.");
        }

        double amount = pricingService.calculateFinalPrice(
                booking.getFlight(), booking.getSeat(), booking.getPassenger());
        method.setBookingId(booking.getBookingId());
        method.setAmount(amount);
        method.processPayment(amount);

        // only save into the map after processPayment succeeds so failed attempts dont block retries
        payments.put(normalizeKey(method.getPaymentId()), method);
        return method;
    }

    // finds the payment by bookingId and refunds it, throwing PaymentFailedException if missing or already refunded
    public void refund(String bookingId) throws PaymentFailedException {
        if (bookingId == null || bookingId.isBlank()) {
            throw new InvalidInputException("Booking ID cannot be empty.");
        }
        String trimmedId = bookingId.trim();

        Payment completed = findPaymentForBooking(trimmedId, PaymentStatus.COMPLETED);
        if (completed != null) {
            completed.refund(completed.getAmount());
            return;
        }

        Payment alreadyRefunded = findPaymentForBooking(trimmedId, PaymentStatus.REFUNDED);
        if (alreadyRefunded != null) {
            throw new PaymentFailedException("Payment for booking " + trimmedId + " has already been refunded.");
        }

        throw new PaymentFailedException("No payment found for booking: " + trimmedId);
    }

    // returns a fresh list of all payments made by this passenger so callers never get null or internal state
    public List<Payment> getHistory(String passengerId) {
        List<Payment> history = new ArrayList<>();
        if (passengerId == null || passengerId.isBlank()) {
            return history;
        }
        String target = passengerId.trim();
        for (Payment payment : payments.values()) {
            if (payment.getPayer() != null
                    && payment.getPayer().getId() != null
                    && payment.getPayer().getId().equalsIgnoreCase(target)) {
                history.add(payment);
            }
        }
        return history;
    }

    // returns a copy of every stored payment for FileStorage.saveAll
    public List<Payment> getAllPayments() {
        return new ArrayList<>(payments.values());
    }

    // looks up a payment by bookingId and throws instead of returning null per contract rules
    public Payment findByBookingId(String bookingId) throws PaymentFailedException {
        if (bookingId == null || bookingId.isBlank()) {
            throw new InvalidInputException("Booking ID cannot be empty.");
        }
        String trimmedId = bookingId.trim();
        Payment completed = findPaymentForBooking(trimmedId, PaymentStatus.COMPLETED);
        if (completed != null) {
            return completed;
        }
        for (Payment payment : payments.values()) {
            if (payment.getBookingId() != null
                    && payment.getBookingId().equalsIgnoreCase(trimmedId)) {
                return payment;
            }
        }
        throw new PaymentFailedException("No payment found for booking: " + trimmedId);
    }

    public Invoice generateInvoice(Booking booking, Payment payment) {
        return new Invoice(booking, payment, pricingService);
    }

    // used only by FileStorage.loadAll so we put the payment in the map without charging or changing any wallet
    public void restorePayment(Payment payment) {
        if (payment == null) {
            throw new InvalidInputException("Payment cannot be null.");
        }
        payments.put(normalizeKey(payment.getPaymentId()), payment);
    }

    private Payment findPaymentForBooking(String bookingId, PaymentStatus requiredStatus) {
        for (Payment payment : payments.values()) {
            if (payment.getBookingId() != null
                    && payment.getBookingId().equalsIgnoreCase(bookingId)
                    && payment.getStatus() == requiredStatus) {
                return payment;
            }
        }
        return null;
    }

    private static String normalizeKey(String id) {
        return id.trim().toUpperCase(Locale.ROOT);
    }
}
