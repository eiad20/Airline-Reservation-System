package airline.flights;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import airline.exceptions.InvalidInputException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CharterFlightTest {

    private Airline airline;
    private Aircraft aircraft;
    private LocalDateTime dep;
    private LocalDateTime arr;

    @BeforeEach
    void setUp() {
        airline = new Airline("EgyptAir", "MS");
        aircraft = new Aircraft("Airbus A320", 180, 6);
        dep = LocalDateTime.of(2026, 12, 16, 14, 0);
        arr = LocalDateTime.of(2026, 12, 16, 16, 0);
    }

    @Test
    void calculatePriceUsesFixedPriceAndTypeIsCharter() {
        CharterFlight flight = new CharterFlight(
                "CH900", "Cairo", "Sharm El Sheikh", dep, arr, 200.0, aircraft, airline, 320.0, 20);

        assertEquals(320.0, flight.calculatePrice(), 1e-6);
        assertEquals("Charter", flight.getFlightType());
        assertEquals(320.0, flight.getFixedPrice(), 1e-6);
        assertEquals(20, flight.getMinPassengers());
        assertTrue(flight.toString().contains("Min Passengers: 20"));
    }

    @Test
    void settersAndConstructorValidateFixedPriceAndMinPassengers() {
        assertThrows(
                InvalidInputException.class,
                () -> new CharterFlight("CH900", "Cairo", "Sharm", dep, arr, 200.0, aircraft, airline, -10.0, 20));
        assertThrows(
                InvalidInputException.class,
                () -> new CharterFlight("CH900", "Cairo", "Sharm", dep, arr, 200.0, aircraft, airline, Double.NaN, 20));
        assertThrows(
                InvalidInputException.class,
                () -> new CharterFlight("CH900", "Cairo", "Sharm", dep, arr, 200.0, aircraft, airline, 320.0, 0));

        CharterFlight flight = new CharterFlight(
                "CH900", "Cairo", "Sharm", dep, arr, 200.0, aircraft, airline, 320.0, 20);
        flight.setFixedPrice(450.0);
        flight.setMinPassengers(30);

        assertEquals(450.0, flight.calculatePrice(), 1e-6);
        assertEquals(30, flight.getMinPassengers());
        assertThrows(InvalidInputException.class, () -> flight.setFixedPrice(-1.0));
        assertThrows(InvalidInputException.class, () -> flight.setFixedPrice(Double.NEGATIVE_INFINITY));
        assertThrows(InvalidInputException.class, () -> flight.setMinPassengers(0));
    }
}
