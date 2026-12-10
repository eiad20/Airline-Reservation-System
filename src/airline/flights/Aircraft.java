package airline.flights;

import airline.exceptions.InvalidInputException;
import java.util.Objects;

/**
 * Represents an aircraft model and its cabin seat layout capacity.
 */
public class Aircraft {
    private String model;
    private int seatCapacity;
    private int seatsPerRow;

    /**
     * Creates an aircraft specification.
   
     * @throws InvalidInputException if {@code model} is empty or counts are not positive
     */
    public Aircraft(String model, int seatCapacity, int seatsPerRow) {
        this.model = validateModel(model);
        this.seatCapacity = validatePositive(seatCapacity, "Seat capacity");
        this.seatsPerRow = validatePositive(seatsPerRow, "Seats per row");
    }

    /**
     * Returns the aircraft model name.
     *
     * @return aircraft model
     */
    public String getModel() {
        return model;
    }

    /**
     * Updates the aircraft model name.
     *
     * @param model new aircraft model name
     * @throws InvalidInputException if {@code model} is {@code null} or blank
     */
    public void setModel(String model) {
        this.model = validateModel(model);
    }

    /**
     * Returns the total number of passenger seats on this aircraft.
     *
     * @return total seat capacity
     */
    public int getSeatCapacity() {
        return seatCapacity;
    }

    /**
     * Updates the total number of passenger seats on this aircraft.
     *
     * @param seatCapacity new seat capacity (must be greater than zero)
     * @throws InvalidInputException if {@code seatCapacity <= 0}
     */
    public void setSeatCapacity(int seatCapacity) {
        this.seatCapacity = validatePositive(seatCapacity, "Seat capacity");
    }

    /**
     * Returns the number of seats arranged per cabin row.
     *
     * @return seats per row
     */
    public int getSeatsPerRow() {
        return seatsPerRow;
    }

    /**
     * Updates the number of seats arranged per cabin row.
     *
     * @param seatsPerRow new seats-per-row count (must be greater than zero)
     * @throws InvalidInputException if {@code seatsPerRow <= 0}
     */
    public void setSeatsPerRow(int seatsPerRow) {
        this.seatsPerRow = validatePositive(seatsPerRow, "Seats per row");
    }

    /**
     * Validates that the aircraft model name is non-null and non-blank.
     *
     * @param model model string to validate
     * @return trimmed model string
     * @throws InvalidInputException if {@code model} is {@code null} or blank
     */
    private static String validateModel(String model) {
        if (model == null || model.isBlank()) {
            throw new InvalidInputException("Aircraft model cannot be empty.");
        }
        return model.trim();
    }

    /**
     * Validates that an integer dimension is strictly positive.
     *
     * @param value     integer value to check
     * @param fieldName label used in validation error messages
     * @return validated positive value
     * @throws InvalidInputException if {@code value <= 0}
     */
    private static int validatePositive(int value, String fieldName) {
        if (value <= 0) {
            throw new InvalidInputException(fieldName + " must be greater than zero.");
        }
        return value;
    }

    /**
     * Returns a formatted summary of the aircraft model and seat layout.
     *
     * @return string representation of this aircraft
     */
    @Override
    public String toString() {
        return model + " [" + seatCapacity + " seats, " + seatsPerRow + "/row]";
    }

    /**
     * Compares this aircraft to another object by model, capacity, and seats per row.
     *
     * @param o object to compare with
     * @return {@code true} if both represent the same aircraft specification
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Aircraft other)) {
            return false;
        }
        return seatCapacity == other.seatCapacity
                && seatsPerRow == other.seatsPerRow
                && Objects.equals(model, other.model);
    }

    /**
     * Computes a hash code from model, seat capacity, and seats per row.
     *
     * @return hash code for this aircraft
     */
    @Override
    public int hashCode() {
        return Objects.hash(model, seatCapacity, seatsPerRow);
    }
}
