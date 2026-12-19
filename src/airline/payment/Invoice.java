package airline.payment;

import airline.booking.Booking;
import airline.exceptions.InvalidInputException;
import airline.flights.Flight;
import airline.booking.Seat;
import airline.users.Passenger;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

public class Invoice {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Booking booking;
    private final Payment payment;
    private final LocalDateTime issuedAt;
    private final double baseFlightPrice;
    private final double seatMultiplier;
    private final double subtotalBeforeDiscount;
    private final double discountRate;
    private final double discountAmount;
    private final double serviceFee;
    private final double totalAmount;

    public Invoice(Booking booking, Payment payment) {
        this(booking, payment, new PricingService(), LocalDateTime.now());
    }

    public Invoice(Booking booking, Payment payment, PricingService pricingService) {
        this(booking, payment, pricingService, LocalDateTime.now());
    }

    // builds the full fare breakdown from the booking and payment so both console and ui can show it
    public Invoice(
            Booking booking,
            Payment payment,
            PricingService pricingService,
            LocalDateTime issuedAt) {
        if (booking == null) {
            throw new InvalidInputException("Booking cannot be null.");
        }
        if (payment == null) {
            throw new InvalidInputException("Payment cannot be null.");
        }
        if (pricingService == null) {
            throw new InvalidInputException("PricingService cannot be null.");
        }
        if (issuedAt == null) {
            throw new InvalidInputException("Issued timestamp cannot be null.");
        }
        if (booking.getFlight() == null || booking.getSeat() == null || booking.getPassenger() == null) {
            throw new InvalidInputException("Booking must have flight, seat, and passenger.");
        }
        if (payment.getBookingId() != null
                && !payment.getBookingId().equalsIgnoreCase(booking.getBookingId())) {
            throw new InvalidInputException("Payment does not belong to this booking.");
        }

        Flight flight = booking.getFlight();
        Seat seat = booking.getSeat();
        Passenger passenger = booking.getPassenger();

        this.booking = booking;
        this.payment = payment;
        this.issuedAt = issuedAt;
        this.baseFlightPrice = PricingService.round2(flight.calculatePrice());
        this.seatMultiplier = seat.getPriceMultiplier();
        this.subtotalBeforeDiscount = pricingService.calculateSeatAdjustedFare(flight, seat);
        this.discountRate = pricingService.getDiscountRate(passenger);
        this.discountAmount = pricingService.calculateDiscountAmount(flight, seat, passenger);
        this.serviceFee = pricingService.getServiceFee();
        // use the actual recorded payment amount when already charged otherwise compute the expected total
        this.totalAmount = payment.getAmount() > 0.0
                ? PricingService.round2(payment.getAmount())
                : pricingService.calculateFinalPrice(flight, seat, passenger);
    }

    public Booking getBooking() {
        return booking;
    }

    public Payment getPayment() {
        return payment;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public double getBaseFlightPrice() {
        return baseFlightPrice;
    }

    public double getSeatMultiplier() {
        return seatMultiplier;
    }

    public double getSubtotalBeforeDiscount() {
        return subtotalBeforeDiscount;
    }

    public double getDiscountRate() {
        return discountRate;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public double getServiceFee() {
        return serviceFee;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    // builds a clean receipt string that PaymentPanel and displayInfo can both reuse
    public String formatReceipt() {
        Flight flight = booking.getFlight();
        Seat seat = booking.getSeat();
        Passenger passenger = booking.getPassenger();

        String methodLabel = payment.getPaymentType();
        if (payment instanceof CreditCardPayment card) {
            CardNetwork net = card.getCardNetwork();
            String brand = net == CardNetwork.UNKNOWN ? "" : net.getDisplayName() + " ";
            methodLabel = methodLabel + " (" + brand + card.getMaskedCardNumber() + ")";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("========== AIRLINE INVOICE ==========\n");
        sb.append("Issued At: ").append(issuedAt.format(TIME_FMT)).append("\n");
        sb.append("Booking ID: ").append(booking.getBookingId()).append("\n");
        sb.append("Payment ID: ").append(payment.getPaymentId()).append("\n");
        sb.append("Payment Status: ").append(payment.getStatus()).append("\n");
        sb.append("Payment Method: ").append(methodLabel).append("\n");
        sb.append("Passenger: ").append(passenger.getName())
                .append(" [").append(passenger.getRole()).append("]\n");
        sb.append("Flight: ").append(flight.getFlightId())
                .append(" (").append(flight.getOrigin()).append(" -> ")
                .append(flight.getDestination()).append(")\n");
        sb.append("Seat: ").append(seat.getSeatNumber())
                .append(" (").append(seat.getSeatClass()).append(")\n");
        sb.append("-------------------------------------\n");
        sb.append(String.format(Locale.ROOT, "Flight Fare:         $%.2f%n", baseFlightPrice));
        sb.append(String.format(Locale.ROOT, "Seat Multiplier:     x%.2f ($%.2f)%n",
                seatMultiplier, subtotalBeforeDiscount));
        sb.append(String.format(Locale.ROOT, "Discount (%.0f%%):      -$%.2f%n",
                discountRate * 100.0, discountAmount));
        sb.append(String.format(Locale.ROOT, "Service Fee:         $%.2f%n", serviceFee));
        sb.append("-------------------------------------\n");
        sb.append(String.format(Locale.ROOT, "TOTAL PAID:          $%.2f%n", totalAmount));
        sb.append("=====================================");
        return sb.toString();
    }

    public void displayInfo() {
        System.out.println(formatReceipt());
    }

    @Override
    public String toString() {
        return String.format(
                Locale.ROOT,
                "Invoice [Booking: %s | Payment: %s (%s) | Total: $%.2f | Status: %s]",
                booking.getBookingId(),
                payment.getPaymentId(),
                payment.getPaymentType(),
                totalAmount,
                payment.getStatus());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Invoice other)) {
            return false;
        }
        return Objects.equals(booking.getBookingId(), other.booking.getBookingId())
                && Objects.equals(payment.getPaymentId(), other.payment.getPaymentId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(booking.getBookingId(), payment.getPaymentId());
    }
}
