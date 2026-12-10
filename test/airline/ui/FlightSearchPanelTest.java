package airline.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import airline.exceptions.InvalidInputException;
import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.CharterFlight;
import airline.flights.DomesticFlight;
import airline.flights.Flight;
import airline.flights.FlightManager;
import airline.flights.InternationalFlight;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FlightSearchPanelTest {

    private FlightSearchPanel panel;
    private Flight domestic;
    private Flight international;
    private Flight charter;

    @BeforeEach
    void setUp() {
        FlightManager manager = new FlightManager();
        Airline egyptAir = new Airline("EgyptAir", "MS");
        Airline lufthansa = new Airline("Lufthansa", "LH");
        Aircraft a320 = new Aircraft("Airbus A320", 180, 6);
        Aircraft b787 = new Aircraft("Boeing 787", 250, 9);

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
                "CH900", "Cairo", "Berlin",
                LocalDateTime.of(2026, 12, 16, 14, 0),
                LocalDateTime.of(2026, 12, 16, 16, 0),
                200.0, a320, egyptAir, 320.0, 20);

        manager.addFlight(domestic);
        manager.addFlight(international);
        manager.addFlight(charter);
        panel = new FlightSearchPanel(manager);
    }

    @Test
    void constructorRejectsNullFlightManager() {
        assertThrows(InvalidInputException.class, () -> new FlightSearchPanel(null));
    }

    @Test
    void searchFlightsAppliesFiltersAndSortOption() {
        List<Flight> byPrice = panel.searchFlights("Cairo", null, LocalDate.of(2026, 12, 15), "price");
        assertEquals(List.of(domestic, international), byPrice);

        List<Flight> byDuration = panel.searchFlights("Cairo", null, null, "DURATION");
        assertEquals(List.of(domestic, charter, international), byDuration);

        List<Flight> byDestination = panel.searchFlights("Cairo", null, null, "destination");
        assertEquals(List.of(domestic, charter, international), byDestination);

        List<Flight> defaultSort = panel.searchFlights("Cairo", null, null, "unknown");
        assertEquals(List.of(international, domestic, charter), defaultSort);
    }

    @Test
    void searchByKeywordAppliesKeywordAndSortOption() {
        List<Flight> egyptAirByPrice = panel.searchByKeyword("EgyptAir", "price");
        assertEquals(List.of(domestic, charter), egyptAirByPrice);

        List<Flight> egyptAirNullSortDefaultsToDeparture = panel.searchByKeyword("EgyptAir", null);
        assertEquals(List.of(domestic, charter), egyptAirNullSortDefaultsToDeparture);
    }
}
