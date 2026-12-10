package airline.flights;

import airline.exceptions.FlightNotFoundException;
import airline.exceptions.InvalidInputException;
import airline.util.SortUtils;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/**
 * Manages the catalog of flights and provides lookup, search, and sorting operations.
 */
public class FlightManager {
    private final HashMap<String, Flight> flights = new HashMap<>();

    //Creates an empty FlightManager with no scheduled flights.
    public FlightManager() {
    }

    /**
     * Registers a new flight in the catalog.
     * @throws InvalidInputException if {@code flight} is {@code null} or a flight with the same ID already exists
     */
    public void addFlight(Flight flight) {
        if (flight == null) {
            throw new InvalidInputException("Flight cannot be null.");
        }
        String key = flight.getFlightId();
        if (flights.containsKey(key)) {
            throw new InvalidInputException("Flight already exists with ID: " + key);
        }
        flights.put(key, flight);
    }

    /**
     * Removes a flight by its unique identifier.
     *
     * @param flightId flight ID to remove
     * @throws InvalidInputException   if {@code flightId} is {@code null} or blank
     * @throws FlightNotFoundException if no flight exists with the given ID
     */
    public void removeFlight(String flightId) throws FlightNotFoundException {
        String key = requireFlightId(flightId);
        if (flights.remove(key) == null) {
            throw new FlightNotFoundException(key);
        }
    }

    /**
     * Finds a flight by its unique identifier.
     *
     * @param flightId flight ID to look up
     * @return the matching flight
     * @throws InvalidInputException   if {@code flightId} is {@code null} or blank
     * @throws FlightNotFoundException if no flight exists with the given ID
     */
    public Flight findById(String flightId) throws FlightNotFoundException {
        String key = requireFlightId(flightId);
        Flight flight = flights.get(key);
        if (flight == null) {
            throw new FlightNotFoundException(key);
        }
        return flight;
    }

    /**
     * Searches flights matching optional origin, destination, and departure date filters.
     * Blank or {@code null} filter arguments are treated as wildcards.
     *
     * @param origin      origin city or airport substring (nullable/blank for any)
     * @param destination destination city or airport substring (nullable/blank for any)
     * @param date        departure date/time whose calendar date must match (nullable for any)
     * @return matching flights sorted by departure time
     */
    public List<Flight> search(String origin, String destination, LocalDateTime date) {
        LocalDate targetDate = date == null ? null : date.toLocalDate();
        String originFilter = normalizeFilter(origin);
        String destFilter = normalizeFilter(destination);

        List<Flight> results = new ArrayList<>();
        for (Flight flight : flights.values()) {
            if (originFilter != null && !containsIgnoreCase(flight.getOrigin(), originFilter)) {
                continue;
            }
            if (destFilter != null && !containsIgnoreCase(flight.getDestination(), destFilter)) {
                continue;
            }
            if (targetDate != null && !flight.getDepartureTime().toLocalDate().equals(targetDate)) {
                continue;
            }
            results.add(flight);
        }
        SortUtils.sort(results, FlightComparators.byDeparture());
        return results;
    }

    /**
     * Convenience overload accepting a {@link LocalDate} departure filter.
     *
     * @param origin      origin city or airport substring (nullable/blank for any)
     * @param destination destination city or airport substring (nullable/blank for any)
     * @param date        departure calendar date (nullable for any)
     * @return matching flights sorted by departure time
     */
    public List<Flight> search(String origin, String destination, LocalDate date) {
        return search(origin, destination, date == null ? null : date.atStartOfDay());
    }

    /**
     * Searches flights matching a free-text keyword via {@link Searchable#matches(String)}.
     *
     * @param keyword search keyword (nullable/blank returns all flights)
     * @return matching flights sorted by departure time
     */
    public List<Flight> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return getSorted(FlightComparators.byDeparture());
        }
        List<Flight> results = new ArrayList<>();
        for (Flight flight : flights.values()) {
            if (flight.matches(keyword)) {
                results.add(flight);
            }
        }
        SortUtils.sort(results, FlightComparators.byDeparture());
        return results;
    }

    /**
     * Returns all flights currently stored in the manager.
     *
     * @return copy of all flights
     */
    public List<Flight> getAllFlights() {
        return new ArrayList<>(flights.values());
    }

    /**
     * Returns all flights sorted using the provided comparator.
     *
     * @param cmp comparator defining sort order
     * @return sorted list of all flights
     * @throws InvalidInputException if {@code cmp} is {@code null}
     */
    public List<Flight> getSorted(Comparator<Flight> cmp) {
        List<Flight> sorted = getAllFlights();
        SortUtils.sort(sorted, cmp);
        return sorted;
    }

    /**
     * Validates that a flight ID argument is non-null and non-blank.
     *
     * @param flightId flight ID to validate
     * @return trimmed flight ID
     * @throws InvalidInputException if {@code flightId} is {@code null} or blank
     */
    private static String requireFlightId(String flightId) {
        if (flightId == null || flightId.isBlank()) {
            throw new InvalidInputException("Flight ID cannot be empty.");
        }
        return flightId.trim();
    }

    /**
     * Normalizes an optional text filter to trimmed lowercase, returning {@code null} when blank.
     *
     * @param value raw filter string
     * @return trimmed lowercase filter, or {@code null} if blank/null
     */
    private static String normalizeFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Performs a case-insensitive substring check against a pre-lowercased filter needle.
     *
     * @param value           candidate field value
     * @param lowercaseNeedle trimmed lowercase needle
     * @return {@code true} if {@code value} contains {@code lowercaseNeedle}
     */
    private static boolean containsIgnoreCase(String value, String lowercaseNeedle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowercaseNeedle);
    }
}
