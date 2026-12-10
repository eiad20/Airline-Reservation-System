package airline.flights;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FlightComparatorsTest {

    private Flight domestic;
    private Flight international;
    private Flight charter;

    @BeforeEach
    void setUp() {
        Airline egyptAir = new Airline("EgyptAir", "MS");
        Airline lufthansa = new Airline("Lufthansa", "LH");
        Aircraft a320 = new Aircraft("Airbus A320", 180, 6);
        Aircraft b787 = new Aircraft("Boeing 787", 250, 9);

        // Prices: domestic=150, charter=320, international=485
        // Departures: international (Dec 15 08:00), domestic (Dec 15 10:00), charter (Dec 16 14:00)
        // Durations: domestic=90m, charter=120m, international=270m
        // Destinations: Aswan, Frankfurt, Sharm El Sheikh
        domestic = new DomesticFlight(
                "MS101", "Cairo", "Aswan",
                LocalDateTime.of(2026, 12, 15, 10, 0),
                LocalDateTime.of(2026, 12, 15, 11, 30),
                150.0, a320, egyptAir);
        international = new InternationalFlight(
                "LH581", "Cairo", "Frankfurt",
                LocalDateTime.of(2026, 12, 15, 8, 0),
                LocalDateTime.of(2026, 12, 15, 12, 30),
                400.0, b787, lufthansa, true, 85.0);
        charter = new CharterFlight(
                "CH900", "Cairo", "Sharm El Sheikh",
                LocalDateTime.of(2026, 12, 16, 14, 0),
                LocalDateTime.of(2026, 12, 16, 16, 0),
                200.0, a320, egyptAir, 320.0, 20);
    }

    @Test
    void byPriceSortsByCalculatedPriceAscending() {
        List<Flight> flights = new ArrayList<>(Arrays.asList(international, charter, domestic));

        flights.sort(FlightComparators.byPrice());

        assertEquals(List.of(domestic, charter, international), flights);
    }

    @Test
    void byDepartureSortsByDepartureTimeAscending() {
        List<Flight> flights = new ArrayList<>(Arrays.asList(charter, domestic, international));

        flights.sort(FlightComparators.byDeparture());

        assertEquals(List.of(international, domestic, charter), flights);
    }

    @Test
    void byDurationSortsByDurationAscending() {
        List<Flight> flights = new ArrayList<>(Arrays.asList(international, charter, domestic));

        flights.sort(FlightComparators.byDuration());

        assertEquals(List.of(domestic, charter, international), flights);
    }

    @Test
    void byDestinationSortsAlphabeticallyIgnoringCaseWithDepartureTieBreaker() {
        Flight earlierBerlin = new DomesticFlight(
                "MS300", "Cairo", "berlin",
                LocalDateTime.of(2026, 12, 14, 9, 0),
                LocalDateTime.of(2026, 12, 14, 13, 0),
                200.0, domestic.getAircraft(), domestic.getAirline());
        Flight laterBerlin = new DomesticFlight(
                "MS301", "Cairo", "Berlin",
                LocalDateTime.of(2026, 12, 15, 9, 0),
                LocalDateTime.of(2026, 12, 15, 13, 0),
                200.0, domestic.getAircraft(), domestic.getAirline());

        List<Flight> flights = new ArrayList<>(Arrays.asList(charter, laterBerlin, domestic, earlierBerlin));

        flights.sort(FlightComparators.byDestination());

        assertEquals(List.of(domestic, earlierBerlin, laterBerlin, charter), flights);
    }
}
