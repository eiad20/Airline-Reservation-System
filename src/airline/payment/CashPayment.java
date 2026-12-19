package airline.payment;

import airline.exceptions.PaymentFailedException;
import airline.users.Passenger;

public class CashPayment extends Payment {

    public CashPayment(Passenger payer) {
        super(payer);
    }

    // full args constructor used when loading saved cash payments from csv
    public CashPayment(
            String paymentId,
            String bookingId,
            double amount,
            PaymentStatus status,
            Passenger payer) {
        super(paymentId, bookingId, amount, status, payer);
    }

    @Override
    public String getPaymentType() {
        return "CASH";
    }

    // cash has no balance field so once the amount is valid we mark it completed
    @Override
    public boolean processPayment(double amount) throws PaymentFailedException {
        double charge = prepareChargeAmount(amount);
        setAmount(charge);
        setStatus(PaymentStatus.COMPLETED);
        return true;
    }

    @Override
    public void refund(double amount) throws PaymentFailedException {
        prepareRefundAmount(amount);
        setStatus(PaymentStatus.REFUNDED);
    }
}
