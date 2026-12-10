package airline.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InsufficientFundsExceptionTest {

    @Test
    void messageConstructor_setsZeroAmountsAndExtendsPaymentFailedException() {
        InsufficientFundsException ex = new InsufficientFundsException("Not enough funds");

        assertEquals("Not enough funds", ex.getMessage());
        assertEquals(0.0, ex.getBalance(), 0.0001);
        assertEquals(0.0, ex.getAmount(), 0.0001);
        assertTrue(ex instanceof PaymentFailedException);
    }

    @Test
    void balanceAndAmountConstructor_storesValuesAndFormatsMessage() {
        InsufficientFundsException ex = new InsufficientFundsException(45.50, 120.00);

        assertEquals(45.50, ex.getBalance(), 0.0001);
        assertEquals(120.00, ex.getAmount(), 0.0001);
        assertTrue(ex.getMessage().contains("Insufficient wallet balance"));
    }
}
