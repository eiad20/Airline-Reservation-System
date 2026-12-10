package airline.ui;

import airline.exceptions.InvalidInputException;
import airline.flights.Flight;
import airline.flights.FlightComparators;
import airline.flights.FlightManager;
import airline.util.SortUtils;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Flight search UI panel controller/view placeholder for M1.
 *
 * <p>Full JavaFX node layout and navigation wiring depend on M5 artifacts
 * ({@code pom.xml} JavaFX dependency, {@code ReservationSystem}, {@code UiErrors},
 * and {@code Navigator}/{@code Screen}) which are not yet present in the repository.
 * Search and sort delegation helpers are ready for the panel to bind once M5 lands.
 */
public class FlightSearchPanel {
    private final FlightManager flightManager;

    /**
     * Creates a flight search panel backed by the given {@link FlightManager}.
     *
     * @param flightManager flight manager used for queries and sorting
     * @throws InvalidInputException if {@code flightManager} is {@code null}
     */
    public FlightSearchPanel(FlightManager flightManager) {
        if (flightManager == null) {
            throw new InvalidInputException("FlightManager cannot be null.");
        }
        this.flightManager = flightManager;
    }

    /**
     * Searches flights by origin, destination, and optional date, then applies a sort order.
     *
     * @param origin      origin filter
     * @param destination destination filter
     * @param date        departure date filter
     * @param sortOption  sort key ("price", "departure", "duration", or "destination")
     * @return matching sorted flights
     */
    public List<Flight> searchFlights(String origin, String destination, LocalDate date, String sortOption) {
        List<Flight> results = flightManager.search(origin, destination, date);
        SortUtils.sort(results, comparatorFor(sortOption));
        return results;
    }

    /**
     * Searches flights by free-text keyword and applies the selected sort order.
     *
     * @param keyword    search keyword
     * @param sortOption sort key ("price", "departure", "duration", or "destination")
     * @return matching sorted flights
     */
    public List<Flight> searchByKeyword(String keyword, String sortOption) {
        List<Flight> results = flightManager.search(keyword);
        SortUtils.sort(results, comparatorFor(sortOption));
        return results;
    }

    /**
     * Resolves a UI sort option name into the corresponding {@link Flight} comparator.
     *
     * @param sortOption sort key ({@code "price"}, {@code "duration"}, {@code "destination"}, or {@code "departure"})
     * @return matching {@link Comparator}, defaulting to departure order
     */
    private static Comparator<Flight> comparatorFor(String sortOption) {
        if (sortOption == null) {
            return FlightComparators.byDeparture();
        }
        return switch (sortOption.trim().toLowerCase(Locale.ROOT)) {
            case "price" -> FlightComparators.byPrice();
            case "duration" -> FlightComparators.byDuration();
            case "destination" -> FlightComparators.byDestination();
            default -> FlightComparators.byDeparture();
        };
    }
}
