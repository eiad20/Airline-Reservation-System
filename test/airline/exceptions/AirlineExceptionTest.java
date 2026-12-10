package airline.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirlineExceptionTest {

    @Test
    void constructor_setsMessageAndIsCheckedException() {
        AirlineException ex = new AirlineException("General airline error");

        assertEquals("General airline error", ex.getMessage());
        assertTrue(Exception.class.isAssignableFrom(AirlineException.class));
        assertFalse(RuntimeException.class.isAssignableFrom(AirlineException.class));
    }
}
