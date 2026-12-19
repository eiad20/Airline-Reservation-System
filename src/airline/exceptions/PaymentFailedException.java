package airline.exceptions;

public class PaymentFailedException extends AirlineException {

    public PaymentFailedException(String message) {
        super(message);
    }

    // keeps the cause from validator or wallet checks while keeping the same message
    public PaymentFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}