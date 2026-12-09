package airline.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InvalidPassengerExceptionTest {

    @Test
    void singleArgConstructor_setsDefaultMessageAndPassengerId() {
        InvalidPassengerException ex = new InvalidPassengerException("PS-999");

        assertEquals("PS-999", ex.getPassengerId());
        assertEquals("Passenger not found: PS-999", ex.getMessage());
        assertTrue(ex instanceof AirlineException);
    }

    @Test
    void twoArgConstructor_setsCustomMessageAndPassengerId() {
        InvalidPassengerException ex = new InvalidPassengerException("PS-998", "User is an admin, not a passenger");

        assertEquals("PS-998", ex.getPassengerId());
        assertEquals("User is an admin, not a passenger", ex.getMessage());
    }
}
