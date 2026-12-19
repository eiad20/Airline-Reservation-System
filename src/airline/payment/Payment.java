package airline.payment;

import airline.exceptions.InvalidInputException;
import airline.exceptions.PaymentFailedException;
import airline.users.Passenger;
import airline.util.IdGenerator;
import java.util.Locale;
import java.util.Objects;

public abstract class Payment implements Payable {
    private final String paymentId;
    private String bookingId;
    private double amount;
    private PaymentStatus status;
    private final Passenger payer;

    // creates a brand new payment with an auto generated PM id starting at 5001
    protected Payment(Passenger payer) {
        if (payer == null) {
            throw new InvalidInputException("Payer cannot be null.");
        }
        this.paymentId = IdGenerator.next("PM", 5001);
        this.bookingId = null;
        this.amount = 0.0;
        this.status = PaymentStatus.PENDING;
        this.payer = payer;
    }

    // full args constructor used when restoring saved payments from csv in FileStorage
    protected Payment(
            String paymentId,
            String bookingId,
            double amount,
            PaymentStatus status,
            Passenger payer) {
        if (paymentId == null || paymentId.isBlank()) {
            throw new InvalidInputException("Payment ID cannot be empty.");
        }
        if (status == null) {
            throw new InvalidInputException("Payment status cannot be null.");
        }
        if (payer == null) {
            throw new InvalidInputException("Payer cannot be null.");
        }
        validateNonNegativeAmount(amount);
        this.paymentId = paymentId.trim();
        this.bookingId = (bookingId == null || bookingId.isBlank()) ? null : bookingId.trim();
        this.amount = roundMoney(amount);
        this.status = status;
        this.payer = payer;
    }

    // each subclass returns CARD or CASH or WALLET so csv storage knows which class to rebuild
    public abstract String getPaymentType();

    public String getPaymentId() {
        return paymentId;
    }

    public String getBookingId() {
        return bookingId;
    }

    // set by PaymentManager right before running processPayment
    public void setBookingId(String bookingId) {
        if (bookingId == null || bookingId.isBlank()) {
            throw new InvalidInputException("Booking ID cannot be empty.");
        }
        this.bookingId = bookingId.trim();
    }

    public double getAmount() {
        return amount;
    }

    // set by PaymentManager after PricingService calculates the final total
    public void setAmount(double amount) {
        validateNonNegativeAmount(amount);
        this.amount = roundMoney(amount);
    }

    public PaymentStatus getStatus() {
        return status;
    }

    protected void setStatus(PaymentStatus status) {
        if (status == null) {
            throw new InvalidInputException("Payment status cannot be null.");
        }
        this.status = status;
    }

    public Passenger getPayer() {
        return payer;
    }

    // checks state and amount before a subclass actually charges so all methods enforce the same rules
    protected double prepareChargeAmount(double chargeAmount) throws PaymentFailedException {
        if (status == PaymentStatus.COMPLETED) {
            throw new PaymentFailedException("Payment has already been completed.");
        }
        if (status == PaymentStatus.REFUNDED) {
            throw new PaymentFailedException("Refunded payment cannot be processed again.");
        }
        if (Double.isNaN(chargeAmount) || Double.isInfinite(chargeAmount) || roundMoney(chargeAmount) <= 0.0) {
            setStatus(PaymentStatus.FAILED);
            throw new PaymentFailedException("Payment amount must be greater than zero.");
        }
        return roundMoney(chargeAmount);
    }

    // makes sure only completed payments can be refunded and rounds both sides before comparing
    protected double prepareRefundAmount(double refundAmount) throws PaymentFailedException {
        if (status != PaymentStatus.COMPLETED) {
            throw new PaymentFailedException("Only completed payments can be refunded.");
        }
        if (Double.isNaN(refundAmount) || Double.isInfinite(refundAmount) || roundMoney(refundAmount) <= 0.0) {
            throw new PaymentFailedException("Refund amount must be greater than zero.");
        }
        double roundedRefund = roundMoney(refundAmount);
        double roundedPaid = roundMoney(this.amount);
        if (roundedRefund > roundedPaid) {
            throw new PaymentFailedException("Refund amount cannot exceed paid amount.");
        }
        return roundedRefund;
    }

    // delegates rounding to PricingService so all money math stays in one place
    protected static double roundMoney(double value) {
        return PricingService.round2(value);
    }

    private static void validateNonNegativeAmount(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value < 0.0) {
            throw new InvalidInputException("Payment amount cannot be negative.");
        }
    }

    public void displayInfo() {
        System.out.println("Payment ID: " + paymentId);
        System.out.println("Type: " + getPaymentType());
        System.out.println("Booking ID: " + (bookingId == null ? "N/A" : bookingId));
        System.out.printf(Locale.ROOT, "Amount: $%.2f%n", amount);
        System.out.println("Status: " + status);
        System.out.println("Payer: " + payer.getName() + " (" + payer.getId() + ")");
    }

    @Override
    public String toString() {
        return String.format(
                Locale.ROOT,
                "[%s] %s | Booking: %s | Amount: $%.2f | Status: %s | Payer: %s",
                getPaymentType(),
                paymentId,
                bookingId == null ? "N/A" : bookingId,
                amount,
                status,
                payer.getId());
    }

    // equality is based only on paymentId per the shared contract
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Payment other)) {
            return false;
        }
        return Objects.equals(paymentId, other.paymentId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(paymentId);
    }
}
