package airline.flights;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import airline.exceptions.InvalidInputException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InternationalFlightTest {

    private Airline airline;
    private Aircraft aircraft;
    private LocalDateTime dep;
    private LocalDateTime arr;

    @BeforeEach
    void setUp() {
        airline = new Airline("Lufthansa", "LH");
        aircraft = new Aircraft("Boeing 787", 250, 9);
        dep = LocalDateTime.of(2026, 12, 15, 8, 0);
        arr = LocalDateTime.of(2026, 12, 15, 12, 30);
    }

    @Test
    void calculatePriceIncludesTaxesAndTypeIsInternational() {
        InternationalFlight flight = new InternationalFlight(
                "LH581", "Cairo", "Frankfurt", dep, arr, 400.0, aircraft, airline, true, 85.0);

        assertEquals(485.0, flight.calculatePrice(), 1e-6);
        assertEquals("International", flight.getFlightType());
        assertTrue(flight.isVisaRequired());
        assertEquals(85.0, flight.getTaxes(), 1e-6);
        assertTrue(flight.toString().contains("Visa: Yes | Taxes: 85.00"));
    }

    @Test
    void matchesIncludesVisaOnlyWhenVisaRequired() {
        InternationalFlight visaFlight = new InternationalFlight(
                "LH581", "Cairo", "Frankfurt", dep, arr, 400.0, aircraft, airline, true, 85.0);
        InternationalFlight noVisaFlight = new InternationalFlight(
                "LH582", "Cairo", "Athens", dep, arr, 300.0, aircraft, airline, false, 40.0);

        assertTrue(visaFlight.matches("visa"));
        assertTrue(visaFlight.matches("  VISA "));
        assertFalse(noVisaFlight.matches("visa"));
        assertTrue(noVisaFlight.matches("Athens"));
        assertTrue(noVisaFlight.toString().contains("Visa: No"));
    }

    @Test
    void taxesValidationRejectsNegativeAndNonFiniteValues() {
        assertThrows(
                InvalidInputException.class,
                () -> new InternationalFlight("LH581", "Cairo", "Frankfurt", dep, arr, 400.0, aircraft, airline, true, -1.0));
        assertThrows(
                InvalidInputException.class,
                () -> new InternationalFlight("LH581", "Cairo", "Frankfurt", dep, arr, 400.0, aircraft, airline, true, Double.NaN));

        InternationalFlight flight = new InternationalFlight(
                "LH581", "Cairo", "Frankfurt", dep, arr, 400.0, aircraft, airline, true, 85.0);
        flight.setVisaRequired(false);
        flight.setTaxes(100.0);

        assertFalse(flight.isVisaRequired());
        assertEquals(500.0, flight.calculatePrice(), 1e-6);
        assertThrows(InvalidInputException.class, () -> flight.setTaxes(-5.0));
        assertThrows(InvalidInputException.class, () -> flight.setTaxes(Double.POSITIVE_INFINITY));
    }
}
