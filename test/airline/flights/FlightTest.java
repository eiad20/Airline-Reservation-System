package airline.flights;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import airline.exceptions.InvalidInputException;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FlightTest {

    private Aircraft aircraft;
    private Airline airline;
    private LocalDateTime dep;
    private LocalDateTime arr;

    private static class StubFlight extends Flight {
        StubFlight(
                String flightId,
                String origin,
                String destination,
                LocalDateTime departureTime,
                LocalDateTime arrivalTime,
                double basePrice,
                Aircraft aircraft,
                Airline airline) {
            super(flightId, origin, destination, departureTime, arrivalTime, basePrice, aircraft, airline);
        }

        @Override
        public double calculatePrice() {
            return getBasePrice();
        }

        @Override
        public String getFlightType() {
            return "Stub";
        }
    }

    @BeforeEach
    void setUp() {
        aircraft = new Aircraft("Airbus A320", 180, 6);
        airline = new Airline("EgyptAir", "MS");
        dep = LocalDateTime.of(2026, 12, 15, 10, 0);
        arr = LocalDateTime.of(2026, 12, 15, 12, 30);
    }

    @Test
    void constructorTrimsStringsAndComputesDuration() {
        Flight flight = new StubFlight(" MS101 ", " Cairo ", " Aswan ", dep, arr, 150.0, aircraft, airline);

        assertEquals("MS101", flight.getFlightId());
        assertEquals("Cairo", flight.getOrigin());
        assertEquals("Aswan", flight.getDestination());
        assertEquals(dep, flight.getDepartureTime());
        assertEquals(arr, flight.getArrivalTime());
        assertEquals(150.0, flight.getBasePrice(), 1e-6);
        assertEquals(aircraft, flight.getAircraft());
        assertEquals(airline, flight.getAirline());
        assertEquals(Duration.ofMinutes(150), flight.getDuration());
    }

    @Test
    void constructorRejectsInvalidFieldsAndSchedule() {
        assertThrows(InvalidInputException.class, () -> new StubFlight(" ", "Cairo", "Aswan", dep, arr, 100, aircraft, airline));
        assertThrows(InvalidInputException.class, () -> new StubFlight("MS1", null, "Aswan", dep, arr, 100, aircraft, airline));
        assertThrows(InvalidInputException.class, () -> new StubFlight("MS1", "Cairo", "", dep, arr, 100, aircraft, airline));
        assertThrows(InvalidInputException.class, () -> new StubFlight("MS1", "Cairo", "Aswan", null, arr, 100, aircraft, airline));
        assertThrows(InvalidInputException.class, () -> new StubFlight("MS1", "Cairo", "Aswan", dep, null, 100, aircraft, airline));
        assertThrows(InvalidInputException.class, () -> new StubFlight("MS1", "Cairo", "Aswan", dep, dep, 100, aircraft, airline));
        assertThrows(InvalidInputException.class, () -> new StubFlight("MS1", "Cairo", "Aswan", arr, dep, 100, aircraft, airline));
        assertThrows(InvalidInputException.class, () -> new StubFlight("MS1", "Cairo", "Aswan", dep, arr, -1, aircraft, airline));
        assertThrows(InvalidInputException.class, () -> new StubFlight("MS1", "Cairo", "Aswan", dep, arr, Double.NaN, aircraft, airline));
        assertThrows(InvalidInputException.class, () -> new StubFlight("MS1", "Cairo", "Aswan", dep, arr, Double.POSITIVE_INFINITY, aircraft, airline));
        assertThrows(InvalidInputException.class, () -> new StubFlight("MS1", "Cairo", "Aswan", dep, arr, 100, null, airline));
        assertThrows(InvalidInputException.class, () -> new StubFlight("MS1", "Cairo", "Aswan", dep, arr, 100, aircraft, null));
    }

    @Test
    void settersValidateAndUpdateState() {
        Flight flight = new StubFlight("MS101", "Cairo", "Aswan", dep, arr, 150.0, aircraft, airline);
        Airline newAirline = new Airline("Nile Air", "NP");
        Aircraft newAircraft = new Aircraft("Boeing 737", 160, 6);
        LocalDateTime laterDep = dep.plusHours(1);
        LocalDateTime laterArr = arr.plusHours(2);

        flight.setFlightId(" NP202 ");
        flight.setOrigin(" Alexandria ");
        flight.setDestination(" Hurghada ");
        flight.setArrivalTime(laterArr);
        flight.setDepartureTime(laterDep);
        flight.setBasePrice(220.5);
        flight.setAircraft(newAircraft);
        flight.setAirline(newAirline);

        assertEquals("NP202", flight.getFlightId());
        assertEquals("Alexandria", flight.getOrigin());
        assertEquals("Hurghada", flight.getDestination());
        assertEquals(laterDep, flight.getDepartureTime());
        assertEquals(laterArr, flight.getArrivalTime());
        assertEquals(220.5, flight.getBasePrice(), 1e-6);
        assertEquals(newAircraft, flight.getAircraft());
        assertEquals(newAirline, flight.getAirline());

        assertThrows(InvalidInputException.class, () -> flight.setDepartureTime(laterArr.plusMinutes(5)));
        assertThrows(InvalidInputException.class, () -> flight.setArrivalTime(laterDep.minusMinutes(5)));
        assertThrows(InvalidInputException.class, () -> flight.setBasePrice(-0.01));
    }

    @Test
    void matchesChecksAllCoreFieldsCaseInsensitively() {
        Flight flight = new StubFlight("MS101", "Cairo", "Aswan", dep, arr, 150.0, aircraft, airline);

        assertTrue(flight.matches("ms101"));
        assertTrue(flight.matches("CAI"));
        assertTrue(flight.matches("aswan"));
        assertTrue(flight.matches("stub"));
        assertTrue(flight.matches("egyptair"));
        assertTrue(flight.matches("ms"));
        assertTrue(flight.matches("a320"));

        assertFalse(flight.matches(null));
        assertFalse(flight.matches("   "));
        assertFalse(flight.matches("Paris"));
    }

    @Test
    void compareToOrdersByDepartureThenFlightIdAndRejectsNull() {
        Flight earlier = new StubFlight("MS200", "Cairo", "Aswan", dep, arr, 150.0, aircraft, airline);
        Flight sameTimeLowerId = new StubFlight("MS100", "Cairo", "Aswan", dep, arr, 150.0, aircraft, airline);
        Flight later = new StubFlight("MS050", "Cairo", "Aswan", dep.plusHours(2), arr.plusHours(2), 150.0, aircraft, airline);

        assertTrue(earlier.compareTo(later) < 0);
        assertTrue(later.compareTo(earlier) > 0);
        assertTrue(sameTimeLowerId.compareTo(earlier) < 0);
        assertEquals(0, earlier.compareTo(new StubFlight("ms200", "Cairo", "Luxor", dep, arr, 99.0, aircraft, airline)));
        assertThrows(NullPointerException.class, () -> earlier.compareTo(null));
    }

    @Test
    void equalsAndHashCodeUseFlightIdAndDisplayInfoPrintsToString() {
        Flight f1 = new StubFlight("MS101", "Cairo", "Aswan", dep, arr, 150.0, aircraft, airline);
        Flight f2 = new StubFlight("MS101", "Cairo", "Luxor", dep.plusDays(1), arr.plusDays(1), 200.0, aircraft, airline);
        Flight f3 = new StubFlight("MS102", "Cairo", "Aswan", dep, arr, 150.0, aircraft, airline);

        assertEquals(f1, f2);
        assertEquals(f1.hashCode(), f2.hashCode());
        assertNotEquals(f1, f3);

        PrintStream originalOut = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
            f1.displayInfo();
        } finally {
            System.setOut(originalOut);
        }
        String printed = buffer.toString(StandardCharsets.UTF_8).trim();
        assertEquals(f1.toString(), printed);
        assertTrue(printed.contains("[Stub] MS101 (MS): Cairo -> Aswan"));
    }
}
