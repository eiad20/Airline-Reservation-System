package airline.payment;

import airline.exceptions.PaymentFailedException;

// common contract for any payment method in the system
public interface Payable {
    boolean processPayment(double amount) throws PaymentFailedException;

    void refund(double amount) throws PaymentFailedException;
}
