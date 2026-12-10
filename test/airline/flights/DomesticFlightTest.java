package airline.flights;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class DomesticFlightTest {

    @Test
    void calculatePriceReturnsBasePriceAndTypeIsDomestic() {
        Airline airline = new Airline("EgyptAir", "MS");
        Aircraft aircraft = new Aircraft("Airbus A320", 180, 6);
        LocalDateTime dep = LocalDateTime.of(2026, 12, 15, 10, 0);
        LocalDateTime arr = LocalDateTime.of(2026, 12, 15, 11, 30);

        DomesticFlight flight = new DomesticFlight("MS101", "Cairo", "Aswan", dep, arr, 150.0, aircraft, airline);

        assertEquals(150.0, flight.calculatePrice(), 1e-6);
        assertEquals("Domestic", flight.getFlightType());
        assertTrue(flight.matches("domestic"));
        assertTrue(flight.toString().startsWith("[Domestic] MS101"));
    }
}
