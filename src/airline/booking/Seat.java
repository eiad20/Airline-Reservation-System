package airline.booking;

import airline.exceptions.InvalidInputException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Abstract base class representing a single seat on an aircraft cabin.
 * Only {@link SeatMap} may change seat availability via {@link #setAvailable(boolean)}.
 */
public abstract class Seat {
    private final String seatNumber;
    private boolean available;
    private final double priceMultiplier;

    /**
     * Constructs an available seat with the given number and price multiplier.
     */
    protected Seat(String seatNumber, double priceMultiplier) {
        this(seatNumber, true, priceMultiplier);
    }

    /**
     * Full-args constructor for persistence or explicit seat state initialization.
     */
    protected Seat(String seatNumber, boolean available, double priceMultiplier) {
        this.seatNumber = normalizeSeatNumber(seatNumber);
        if (Double.isNaN(priceMultiplier) || Double.isInfinite(priceMultiplier) || priceMultiplier <= 0.0) {
            throw new InvalidInputException("Seat price multiplier must be positive.");
        }
        this.available = available;
        this.priceMultiplier = priceMultiplier;
    }

    /**
     * Returns the cabin class discriminator (e.g., {@code "ECONOMY"}, {@code "BUSINESS"}, {@code "FIRST"}).
     */
    public abstract String getSeatClass();

    /**
     * Returns the list of complimentary extra services included with this seat class.
     */
    public abstract List<String> getExtraServices();

    /**
     * Returns the normalized seat identifier (e.g., {@code "12A"}).
     */
    public String getSeatNumber() {
        return seatNumber;
    }

    /**
     * Returns {@code true} if the seat is currently unreserved.
     */
    public boolean isAvailable() {
        return available;
    }

    /**
     * Returns the fare multiplier applied for this seat class.
     */
    public double getPriceMultiplier() {
        return priceMultiplier;
    }

    /**
     * Package-private mutator owned exclusively by {@link SeatMap} (Shared Contract v2.1).
     */
    void setAvailable(boolean available) {
        this.available = available;
    }

    /**
     * Prints a formatted summary of this seat to standard output.
     */
    public void displayInfo() {
        System.out.println(this);
    }

    @Override
    public String toString() {
        return String.format(
                Locale.ROOT,
                "Seat %s [%s | %.1fx | %s]",
                seatNumber,
                getSeatClass(),
                priceMultiplier,
                available ? "AVAILABLE" : "OCCUPIED");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Seat other)) {
            return false;
        }
        return Objects.equals(seatNumber, other.seatNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(seatNumber);
    }

    static String normalizeSeatNumber(String seatNumber) {
        if (seatNumber == null || seatNumber.isBlank()) {
            throw new InvalidInputException("Seat number cannot be blank.");
        }
        return seatNumber.trim().toUpperCase(Locale.ROOT);
    }
}
