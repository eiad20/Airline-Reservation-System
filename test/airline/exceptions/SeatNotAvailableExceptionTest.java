package airline.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeatNotAvailableExceptionTest {

    @Test
    void singleArgConstructor_setsDefaultMessageAndSeatNumber() {
        SeatNotAvailableException ex = new SeatNotAvailableException("12A");

        assertEquals("12A", ex.getSeatNumber());
        assertEquals("Seat 12A is not available or does not exist.", ex.getMessage());
        assertTrue(ex instanceof AirlineException);
    }

    @Test
    void twoArgConstructor_setsCustomMessageAndSeatNumber() {
        SeatNotAvailableException ex = new SeatNotAvailableException("1B", "Seat already reserved");

        assertEquals("1B", ex.getSeatNumber());
        assertEquals("Seat already reserved", ex.getMessage());
    }
}
