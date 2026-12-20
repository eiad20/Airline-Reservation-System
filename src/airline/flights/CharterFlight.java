package airline.flights;

import airline.exceptions.InvalidInputException;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Represents a chartered flight with a fixed charter rate and minimum passenger threshold.
 */
public class CharterFlight extends Flight {
    private double fixedPrice;
    private int minPassengers;

    /**
     * Constructs a charter flight with a fixed price and minimum passenger requirement.
     *
     * @param flightId      unique flight identifier
     * @param origin        departure city or airport
     * @param destination   arrival city or airport
     * @param departureTime scheduled departure timestamp
     * @param arrivalTime   scheduled arrival timestamp
     * @param basePrice     non-negative base reference price
     * @param aircraft      assigned aircraft
     * @param airline       operating airline
     * @param fixedPrice    non-negative fixed charter price
     * @param minPassengers minimum required passengers (must be greater than zero)
     * @throws InvalidInputException if {@code fixedPrice} is invalid or {@code minPassengers <= 0}
     */
    public CharterFlight(
            String flightId,
            String origin,
            String destination,
            LocalDateTime departureTime,
            LocalDateTime arrivalTime,
            double basePrice,
            Aircraft aircraft,
            Airline airline,
            double fixedPrice,
            int minPassengers) {
        super(flightId, origin, destination, departureTime, arrivalTime, basePrice, aircraft, airline);
        this.fixedPrice = validateFixedPrice(fixedPrice);
        this.minPassengers = validateMinPassengers(minPassengers, aircraft);
    }

    /**
     * Returns the fixed charter rate for this flight.
     *
     * @return fixed charter price
     */
    public double getFixedPrice() {
        return fixedPrice;
    }

    /**
     * Updates the fixed charter rate for this flight.
     *
     * @param fixedPrice non-negative fixed charter price
     * @throws InvalidInputException if {@code fixedPrice} is negative, {@code NaN}, or infinite
     */
    public void setFixedPrice(double fixedPrice) {
        this.fixedPrice = validateFixedPrice(fixedPrice);
    }

    /**
     * Returns the minimum number of passengers required to operate the charter.
     *
     * @return minimum passenger count
     */
    public int getMinPassengers() {
        return minPassengers;
    }

    /**
     * Updates the minimum number of passengers required to operate the charter.
     *
     * @param minPassengers positive minimum passenger count
     * @throws InvalidInputException if {@code minPassengers <= 0}
     */
    public void setMinPassengers(int minPassengers) {
        this.minPassengers = validateMinPassengers(minPassengers, getAircraft());
    }

    /**
     * Validates that the charter fixed price is finite and non-negative.
     *
     * @param fixedPrice price to check
     * @return validated fixed price
     * @throws InvalidInputException if {@code fixedPrice} is negative, {@code NaN}, or infinite
     */
    private static double validateFixedPrice(double fixedPrice) {
        if (Double.isNaN(fixedPrice) || Double.isInfinite(fixedPrice) || fixedPrice < 0) {
            throw new InvalidInputException("Fixed price cannot be negative.");
        }
        return fixedPrice;
    }

    /**
     * Validates that the minimum passenger count is strictly positive.
     *
     * @param minPassengers minimum passenger count to check
     * @return validated minimum passenger count
     * @throws InvalidInputException if {@code minPassengers <= 0}
     */
    private static int validateMinPassengers(int minPassengers, Aircraft aircraft) {
        if (minPassengers <= 0) {
            throw new InvalidInputException("Minimum passengers must be greater than zero.");
        }
        if (aircraft != null && minPassengers > aircraft.getSeatCapacity()) {
            throw new InvalidInputException(
                    "Minimum passengers (" + minPassengers
                            + ") cannot exceed aircraft capacity (" + aircraft.getSeatCapacity() + ").");
        }
        return minPassengers;
    }

    /**
     * Returns the charter flight price, equal to {@code fixedPrice}.
     *
     * @return fixed charter price
     */
    @Override
    public double calculatePrice() {
        return fixedPrice;
    }

    /**
     * Returns {@code "Charter"} as the flight type label.
     *
     * @return {@code "Charter"}
     */
    @Override
    public String getFlightType() {
        return "Charter";
    }

    /**
     * Appends the minimum passenger threshold to the base flight summary.
     *
     * @return formatted charter flight summary
     */
    @Override
    public String toString() {
        return super.toString() + String.format(Locale.ROOT, " | Min Passengers: %d", minPassengers);
    }
}
