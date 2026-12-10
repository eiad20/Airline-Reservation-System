package airline.flights;

import airline.exceptions.InvalidInputException;
import java.util.Objects;

/**
 * Represents an airline carrier operating scheduled flights.
 */
public class Airline {
    private String name;
    private String code;

    /**
     * Creates a new airline with a display name and IATA/ICAO code.
     *
     * @param name airline display name
     * @param code airline carrier code
     * @throws InvalidInputException if {@code name} or {@code code} is {@code null} or blank
     */
    public Airline(String name, String code) {
        this.name = validateText(name, "Airline name");
        this.code = validateText(code, "Airline code");
    }

    /**
     * Returns the airline display name.
     *
     * @return airline name
     */
    public String getName() {
        return name;
    }

    /**
     * Updates the airline display name.
     *
     * @param name new airline name
     * @throws InvalidInputException if {@code name} is {@code null} or blank
     */
    public void setName(String name) {
        this.name = validateText(name, "Airline name");
    }

    /**
     * Returns the airline carrier code.
     *
     * @return airline code
     */
    public String getCode() {
        return code;
    }

    /**
     * Updates the airline carrier code.
     *
     * @param code new airline code
     * @throws InvalidInputException if {@code code} is {@code null} or blank
     */
    public void setCode(String code) {
        this.code = validateText(code, "Airline code");
    }

    /**
     * Validates that a text field is non-null and non-blank, returning its trimmed value.
     *
     * @param value     input string to validate
     * @param fieldName label used in validation error messages
     * @return trimmed non-blank string
     * @throws InvalidInputException if {@code value} is {@code null} or blank
     */
    private static String validateText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new InvalidInputException(fieldName + " cannot be empty.");
        }
        return value.trim();
    }

    /**
     * Returns a formatted string containing the airline name and code.
     *
     * @return string representation of this airline
     */
    @Override
    public String toString() {
        return name + " (" + code + ")";
    }

    /**
     * Compares this airline to another object based on name and code.
     *
     * @param o object to compare with
     * @return {@code true} if both represent the same airline name and code
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Airline other)) {
            return false;
        }
        return Objects.equals(name, other.name) && Objects.equals(code, other.code);
    }

    /**
     * Computes a hash code based on the airline name and code.
     *
     * @return hash code for this airline
     */
    @Override
    public int hashCode() {
        return Objects.hash(name, code);
    }
}
