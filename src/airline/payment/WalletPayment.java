package airline.payment;

import airline.exceptions.InsufficientFundsException;
import airline.exceptions.InvalidInputException;
import airline.exceptions.PaymentFailedException;
import airline.users.Passenger;

public class WalletPayment extends Payment {

    public WalletPayment(Passenger payer) {
        super(payer);
    }

    // full args constructor used when loading saved wallet payments from csv
    public WalletPayment(
            String paymentId,
            String bookingId,
            double amount,
            PaymentStatus status,
            Passenger payer) {
        super(paymentId, bookingId, amount, status, payer);
    }

    @Override
    public String getPaymentType() {
        return "WALLET";
    }

    // wallet payment keeps no balance of its own and withdraws directly from the payer wallet
    @Override
    public boolean processPayment(double amount) throws PaymentFailedException {
        double charge = prepareChargeAmount(amount);
        try {
            getPayer().withdraw(charge);
        } catch (InsufficientFundsException e) {
            setStatus(PaymentStatus.FAILED);
            throw e;
        } catch (InvalidInputException e) {
            setStatus(PaymentStatus.FAILED);
            throw new PaymentFailedException(e.getMessage(), e);
        }
        setAmount(charge);
        setStatus(PaymentStatus.COMPLETED);
        return true;
    }

    // refunds by depositing the money back into the passenger wallet
    @Override
    public void refund(double amount) throws PaymentFailedException {
        double refundAmount = prepareRefundAmount(amount);
        getPayer().deposit(refundAmount);
        setStatus(PaymentStatus.REFUNDED);
    }
}
