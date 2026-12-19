package airline.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentFailedExceptionTest {

    @Test
    void constructor_setsMessageAndExtendsAirlineException() {
        PaymentFailedException ex = new PaymentFailedException("Card declined");

        assertEquals("Card declined", ex.getMessage());
        assertTrue(ex instanceof AirlineException);
    }

    @Test
    void causeConstructor_keepsMessageAndUnderlyingCause() {
        InvalidInputException cause = new InvalidInputException("Card is expired.");
        PaymentFailedException ex = new PaymentFailedException(cause.getMessage(), cause);

        assertEquals("Card is expired.", ex.getMessage());
        assertSame(cause, ex.getCause());
    }
}
