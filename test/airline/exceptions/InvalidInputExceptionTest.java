package airline.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InvalidInputExceptionTest {

    @Test
    void constructor_setsMessageAndIsUncheckedRuntimeException() {
        InvalidInputException ex = new InvalidInputException("Email is required.");

        assertEquals("Email is required.", ex.getMessage());
        assertTrue(RuntimeException.class.isAssignableFrom(InvalidInputException.class));
    }
}
