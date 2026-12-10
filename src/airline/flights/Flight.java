package airline.flights;

import airline.exceptions.InvalidInputException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;

/**
 * Abstract base class representing a scheduled flight.
 */
public abstract class Flight implements Searchable, Comparable<Flight> {
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private String flightId;
    private String origin;
    private String destination;
    private LocalDateTime departureTime;
    private LocalDateTime arrivalTime;
    private double basePrice;
    private Aircraft aircraft;
    private Airline airline;

    /**
     * Constructs a flight with validated schedule, pricing, airline, and aircraft details.
     * unique flight identifier
     * departure city or airport
     * arrival city or airport
     * scheduled departure timestamp
     * scheduled arrival timestamp (must be after {@code departureTime})
     * non-negative base ticket price
     * assigned aircraft
     * operating airline
     * @throws InvalidInputException if any argument is null, blank, negative, or has an invalid schedule
     */
    protected Flight(
            String flightId,
            String origin,
            String destination,
            LocalDateTime departureTime,
            LocalDateTime arrivalTime,
            double basePrice,
            Aircraft aircraft,
            Airline airline) {

        this.flightId = requireNonBlank(flightId, "Flight ID");
        this.origin = requireNonBlank(origin, "Origin");
        this.destination = requireNonBlank(destination, "Destination");
        validateSchedule(departureTime, arrivalTime);
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
        this.basePrice = validateNonNegative(basePrice, "Base price");
        this.aircraft = requireNonNull(aircraft, "Aircraft");
        this.airline = requireNonNull(airline, "Airline");
    }

    /**
     * Calculates the total flight price before seat class or passenger discounts.
     * @return calculated flight price*/
    public abstract double calculatePrice();

    /**
     * Returns the category name of this flight (e.g., Domestic, International, Charter).
     * @return flight type label*/
    public abstract String getFlightType();

    /**
     * Prints a formatted summary of this flight to standard output.
     */
    public void displayInfo() {
        System.out.println(this);
    }

    /**
     * Compares flights by departure time ascending, breaking ties case-insensitively by flight ID.
     * @param other the other flight to compare to
     * @return negative, zero, or positive integer according to {@link Comparable} contract
     * @throws NullPointerException if {@code other} is {@code null}
     */
    @Override
    public int compareTo(Flight other) {
        Objects.requireNonNull(other, "Cannot compare flight to null.");
        int timeCmp = this.departureTime.compareTo(other.departureTime);
        if (timeCmp != 0) {
            return timeCmp;
        }
        return this.flightId.compareToIgnoreCase(other.flightId);
    }

    /**
     * Checks whether any core flight attribute matches the given keyword (case-insensitive).
     * @param keyword search keyword to match against ID, route, type, airline, or aircraft
     * @return {@code true} if a match is found; {@code false} if {@code keyword} is null, blank, or unmatched
     */
    @Override
    public boolean matches(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return false;
        }
        String needle = keyword.trim().toLowerCase(Locale.ROOT); //the keyword lowercased
        return containsIgnoreCase(flightId, needle)
                || containsIgnoreCase(origin, needle)
                || containsIgnoreCase(destination, needle)
                || containsIgnoreCase(getFlightType(), needle)
                || containsIgnoreCase(airline.getName(), needle)
                || containsIgnoreCase(airline.getCode(), needle)
                || containsIgnoreCase(aircraft.getModel(), needle);
    }

    /**
     * Calculates the scheduled duration between departure and arrival.
     * @return flight duration
     */
    public Duration getDuration() {
        return Duration.between(departureTime, arrivalTime);
    }


     //Returns the unique flight identifier.
    public String getFlightId() {
        return flightId;
    }

    /**
     * Updates the unique flight identifier
     * @throws InvalidInputException if {@code flightId} is {@code null} or blank
     */
    public void setFlightId(String flightId) {
        this.flightId = requireNonBlank(flightId, "Flight ID");
    }

    
    //Returns the origin city or airport.
    public String getOrigin() {
        return origin;
    }

    /**
     * Updates the origin city or airport.
     * @throws InvalidInputException if {@code origin} is {@code null} or blank
     */
    public void setOrigin(String origin) {
        this.origin = requireNonBlank(origin, "Origin");
    }

    
    //Returns the destination city or airport.
    public String getDestination() {
        return destination;
    }

    /**
     * Updates the destination city or airport.
     * @throws InvalidInputException if {@code destination} is {@code null} or blank
     */
    public void setDestination(String destination) {
        this.destination = requireNonBlank(destination, "Destination");
    }

    
    //Returns the scheduled departure timestamp.
    public LocalDateTime getDepartureTime() {
        return departureTime;
    }

    /**
     * Updates the scheduled departure timestamp while ensuring arrival remains after departure.
     * @throws InvalidInputException if {@code departureTime} is {@code null} or not before {@code arrivalTime}
     */
    public void setDepartureTime(LocalDateTime departureTime) {
        validateSchedule(departureTime, this.arrivalTime);
        this.departureTime = departureTime;
    }

    /**
     * Returns the scheduled arrival timestamp.
     */
    public LocalDateTime getArrivalTime() {
        return arrivalTime;
    }

    /**
     * Updates the scheduled arrival timestamp while ensuring it stays after departure.
     * @throws InvalidInputException if {@code arrivalTime} is {@code null} or not after {@code departureTime}
     */
    public void setArrivalTime(LocalDateTime arrivalTime) {
        validateSchedule(this.departureTime, arrivalTime);
        this.arrivalTime = arrivalTime;
    }

    
    //Returns the base fare before flight-type surcharges or seat/passenger adjustments
    public double getBasePrice() {
        return basePrice;
    }

    /**
     * Updates the base fare for this flight.
     * @throws InvalidInputException if {@code basePrice} is negative, {@code NaN}, or infinite
     */
    public void setBasePrice(double basePrice) {
        this.basePrice = validateNonNegative(basePrice, "Base price");
    }

    
    //Returns the aircraft assigned to this flight.
    public Aircraft getAircraft() {
        return aircraft;
    }

    /**
     * Assigns an aircraft to this flight.
     * @throws InvalidInputException if {@code aircraft} is {@code null}
     */
    public void setAircraft(Aircraft aircraft) {
        this.aircraft = requireNonNull(aircraft, "Aircraft");
    }

    //Returns the airline operating this flight.
    public Airline getAirline() {
        return airline;
    }

    /**
     * Assigns the operating airline for this flight.
     * @throws InvalidInputException if {@code airline} is {@code null}
     */
    public void setAirline(Airline airline) {
        this.airline = requireNonNull(airline, "Airline");
    }

    //Returns a formatted single-line summary of the flight's type, route, schedule, price, and aircraft.    
    @Override
    public String toString() {
        return String.format(
                Locale.ROOT,
                "[%s] %s (%s): %s -> %s | Dep: %s | Arr: %s | Price: %.2f | %s",
                getFlightType(),
                flightId,
                airline.getCode(),
                origin,
                destination,
                departureTime.format(DISPLAY_FMT),
                arrivalTime.format(DISPLAY_FMT),
                calculatePrice(),
                aircraft.getModel());
    }

    /**
     * Compares flights by their unique {@code flightId}.
     *o object to compare with
     * @return {@code true} if both objects are flights with the same {@code flightId}
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Flight other)) {
            return false;
        }
        return Objects.equals(flightId, other.flightId);
    }

    /**
     * Computes a hash code based on {@code flightId}.
     * @return hash code for this flight
     */
    @Override
    public int hashCode() {
        return Objects.hash(flightId);
    }

    //-----------------------------------------data validation------------------------------------------
    
    /**
     * Validates that a string field is non-null and non-blank, returning its trimmed value.
     * @param value     input string
     * @param fieldName label for error reporting
     * @return trimmed string
     * @throws InvalidInputException if {@code value} is {@code null} or blank
     */
    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new InvalidInputException(fieldName + " cannot be empty.");
        }
        return value.trim();
    }

    /**
     * Validates that an object reference is non-null.
     *
     * @param value     reference to check
     * @param fieldName label for error reporting
     * @param <T>       value type
     * @return non-null reference
     * @throws InvalidInputException if {@code value} is {@code null}
     */
    private static <T> T requireNonNull(T value, String fieldName) {
        if (value == null) {
            throw new InvalidInputException(fieldName + " cannot be null.");
        }
        return value;
    }

    /**
     * Validates that a numeric value is finite and non-negative.
     *
     * @param value     numeric value to validate
     * @param fieldName label for error reporting
     * @return validated value
     * @throws InvalidInputException if {@code value} is negative, {@code NaN}, or infinite
     */
    private static double validateNonNegative(double value, String fieldName) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value < 0) {
            throw new InvalidInputException(fieldName + " cannot be negative.");
        }
        return value;
    }

    /**
     * Validates that departure and arrival timestamps are present and ordered chronologically.
     *
     * @param departure scheduled departure time
     * @param arrival   scheduled arrival time
     * @throws InvalidInputException if either timestamp is {@code null} or {@code arrival} is not after {@code departure}
     */
    private static void validateSchedule(LocalDateTime departure, LocalDateTime arrival) {
        if (departure == null || arrival == null) {
            throw new InvalidInputException("Departure and arrival times cannot be null.");
        }
        if (!arrival.isAfter(departure)) {
            throw new InvalidInputException("Arrival time must be after departure time.");
        }
    }

    /**
     * Performs a case-insensitive substring check against a pre-lowercased needle.
     *
     * @param value           candidate string
     * @param lowercaseNeedle trimmed lowercase search needle
     * @return {@code true} if {@code value} contains {@code lowercaseNeedle}
     */
    private static boolean containsIgnoreCase(String value, String lowercaseNeedle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowercaseNeedle);
    }
}
