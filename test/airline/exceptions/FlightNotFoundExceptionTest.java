package airline.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FlightNotFoundExceptionTest {

    @Test
    void singleArgConstructor_setsDefaultMessageAndFlightId() {
        FlightNotFoundException ex = new FlightNotFoundException("FL-101");

        assertEquals("FL-101", ex.getFlightId());
        assertEquals("Flight not found: FL-101", ex.getMessage());
        assertTrue(ex instanceof AirlineException);
    }

    @Test
    void twoArgConstructor_setsCustomMessageAndFlightId() {
        FlightNotFoundException ex = new FlightNotFoundException("FL-102", "No flight scheduled");

        assertEquals("FL-102", ex.getFlightId());
        assertEquals("No flight scheduled", ex.getMessage());
    }
}
