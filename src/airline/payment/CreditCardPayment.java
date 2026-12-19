package airline.payment;

import airline.exceptions.InvalidInputException;
import airline.exceptions.PaymentFailedException;
import airline.users.Passenger;
import airline.users.Validator;

public class CreditCardPayment extends Payment {
    private final String cardNumber;
    private final String expiry;

    // card validation happens inside processPayment not here so bad cards throw PaymentFailedException as agreed in the contract
    public CreditCardPayment(Passenger payer, String cardNumber, String expiry) {
        super(payer);
        this.cardNumber = cardNumber;
        this.expiry = expiry;
    }

    // full args constructor for restoring saved card payments from csv without re-running expiry checks
    public CreditCardPayment(
            String paymentId,
            String bookingId,
            double amount,
            PaymentStatus status,
            Passenger payer,
            String cardNumber,
            String expiry) {
        super(paymentId, bookingId, amount, status, payer);
        this.cardNumber = cardNumber;
        this.expiry = expiry;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public String getExpiry() {
        return expiry;
    }

    public CardNetwork getCardNetwork() {
        return CardNetwork.detect(cardNumber);
    }

    // masks everything except the last 4 digits so invoices and ui dont print the full number
    public String getMaskedCardNumber() {
        if (cardNumber == null) {
            return "****";
        }
        String digits = cardNumber.replaceAll("[\\s-]", "");
        if (digits.length() < 4) {
            return "****";
        }
        return "****-****-****-" + digits.substring(digits.length() - 4);
    }

    @Override
    public String getPaymentType() {
        return "CARD";
    }

    // catches InvalidInputException from Validator.validateCard and converts it to PaymentFailedException with the same message
    @Override
    public boolean processPayment(double amount) throws PaymentFailedException {
        double charge = prepareChargeAmount(amount);
        try {
            Validator.validateCard(cardNumber, expiry);
        } catch (InvalidInputException e) {
            setStatus(PaymentStatus.FAILED);
            throw new PaymentFailedException(e.getMessage(), e);
        }
        setAmount(charge);
        setStatus(PaymentStatus.COMPLETED);
        return true;
    }

    @Override
    public void refund(double amount) throws PaymentFailedException {
        prepareRefundAmount(amount);
        setStatus(PaymentStatus.REFUNDED);
    }

    @Override
    public String toString() {
        CardNetwork network = getCardNetwork();
        String brandPrefix = network == CardNetwork.UNKNOWN ? "" : network.getDisplayName() + " ";
        return super.toString() + " | Card: " + brandPrefix + getMaskedCardNumber();
    }
}
