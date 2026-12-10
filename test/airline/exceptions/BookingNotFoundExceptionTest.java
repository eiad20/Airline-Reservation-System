package airline.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BookingNotFoundExceptionTest {

    @Test
    void singleArgConstructor_setsDefaultMessageAndBookingId() {
        BookingNotFoundException ex = new BookingNotFoundException("BK-1001");

        assertEquals("BK-1001", ex.getBookingId());
        assertEquals("Booking not found or not confirmed: BK-1001", ex.getMessage());
        assertTrue(ex instanceof AirlineException);
    }

    @Test
    void twoArgConstructor_setsCustomMessageAndBookingId() {
        BookingNotFoundException ex = new BookingNotFoundException("BK-1002", "Booking was cancelled");

        assertEquals("BK-1002", ex.getBookingId());
        assertEquals("Booking was cancelled", ex.getMessage());
    }
}
