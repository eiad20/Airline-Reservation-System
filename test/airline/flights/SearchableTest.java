package airline.flights;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class SearchableTest {

    @Test
    void matchesWorksPolymorphicallyAcrossFlightImplementations() {
        Airline airline = new Airline("EgyptAir", "MS");
        Aircraft aircraft = new Aircraft("Airbus A320", 180, 6);
        LocalDateTime dep = LocalDateTime.of(2026, 12, 20, 9, 0);
        LocalDateTime arr = LocalDateTime.of(2026, 12, 20, 12, 0);

        List<Searchable> items = List.of(
                new DomesticFlight("MS101", "Cairo", "Luxor", dep, arr, 120.0, aircraft, airline),
                new InternationalFlight("MS777", "Cairo", "London", dep, arr.plusHours(3), 500.0, aircraft, airline, true, 75.0),
                new CharterFlight("CH500", "Cairo", "Hurghada", dep, arr, 200.0, aircraft, airline, 300.0, 15)
        );

        for (Searchable item : items) {
            assertTrue(item.matches("cairo"));
            assertTrue(item.matches("MS"));
            assertFalse(item.matches("Tokyo"));
        }

        assertFalse(items.get(0).matches("visa"));
        assertTrue(items.get(1).matches("VISA"));
        assertTrue(items.get(2).matches("charter"));
    }

    @Test
    void customSearchableImplementationCanBeTestedThroughContract() {
        Searchable exactTag = keyword -> "VIP".equalsIgnoreCase(keyword);

        assertTrue(exactTag.matches("vip"));
        assertFalse(exactTag.matches("regular"));
    }
}
