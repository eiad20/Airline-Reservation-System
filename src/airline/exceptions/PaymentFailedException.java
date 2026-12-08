package airline.exceptions;

public class PaymentFailedException extends AirlineException {

    public PaymentFailedException(String message) {
        super(message);
    }
}