package airline.flights;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import airline.exceptions.FlightNotFoundException;
import airline.exceptions.InvalidInputException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FlightManagerTest {

    private FlightManager manager;
    private Flight domestic;
    private Flight international;
    private Flight charter;

    @BeforeEach
    void setUp() {
        manager = new FlightManager();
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
                "CH900", "Alexandria", "Sharm El Sheikh",
                LocalDateTime.of(2026, 12, 16, 14, 0),
                LocalDateTime.of(2026, 12, 16, 16, 0),
                200.0, a320, egyptAir, 320.0, 20);

        manager.addFlight(domestic);
        manager.addFlight(international);
        manager.addFlight(charter);
    }

    @Test
    void addFlightRejectsNullAndDuplicateFlightId() {
        assertThrows(InvalidInputException.class, () -> manager.addFlight(null));
        assertThrows(InvalidInputException.class, () -> manager.addFlight(domestic));
    }

    @Test
    void findByIdReturnsFlightOrThrowsForInvalidOrMissingId() throws FlightNotFoundException {
        assertSame(international, manager.findById("  LH581 "));
        assertThrows(InvalidInputException.class, () -> manager.findById(null));
        assertThrows(InvalidInputException.class, () -> manager.findById("  "));
        assertThrows(FlightNotFoundException.class, () -> manager.findById("NOPE999"));
    }

    @Test
    void removeFlightDeletesFlightAndThrowsWhenMissing() throws FlightNotFoundException {
        manager.removeFlight("CH900");

        assertEquals(2, manager.getAllFlights().size());
        assertThrows(FlightNotFoundException.class, () -> manager.findById("CH900"));
        assertThrows(FlightNotFoundException.class, () -> manager.removeFlight("CH900"));
        assertThrows(InvalidInputException.class, () -> manager.removeFlight(" "));
    }

    @Test
    void searchByOriginDestinationAndDateFiltersAndSortsByDeparture() {
        List<Flight> dec15Cairo = manager.search("cairo", null, LocalDateTime.of(2026, 12, 15, 23, 59));
        assertEquals(List.of(international, domestic), dec15Cairo);

        List<Flight> toAswan = manager.search("", "aswan", (LocalDate) null);
        assertEquals(List.of(domestic), toAswan);

        List<Flight> allWildcard = manager.search(null, null, (LocalDate) null);
        assertEquals(List.of(international, domestic, charter), allWildcard);
    }

    @Test
    void searchByKeywordDelegatesToSearchableAndHandlesBlankAsAllSorted() {
        assertEquals(List.of(domestic, charter), manager.search("EgyptAir"));
        assertEquals(List.of(international), manager.search("visa"));
        assertEquals(List.of(international, domestic, charter), manager.search("  "));
        assertEquals(List.of(international, domestic, charter), manager.search((String) null));
    }

    @Test
    void getAllFlightsReturnsDefensiveCopyAndGetSortedAppliesComparator() {
        List<Flight> copy = manager.getAllFlights();
        copy.clear();

        assertEquals(3, manager.getAllFlights().size());
        assertEquals(List.of(domestic, charter, international), manager.getSorted(FlightComparators.byPrice()));
        assertThrows(InvalidInputException.class, () -> manager.getSorted(null));
    }
}
