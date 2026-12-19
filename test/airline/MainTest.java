package airline;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

// Main is a JavaFX Application, so this only checks the wiring that works without the UI.
class MainTest {

    @Test
    void reservationSystem_createsAllFourManagersOnce() {
        ReservationSystem rs = new ReservationSystem();
        assertNotNull(rs.getFlightManager());
        assertNotNull(rs.getUserManager());
        assertNotNull(rs.getBookingManager());
        assertNotNull(rs.getPaymentManager());
    }
}
