package airline.flights;

import airline.exceptions.InvalidInputException;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Represents an international flight with optional visa requirements and international taxes.
 */
public class InternationalFlight extends Flight {
    private boolean visaRequired;
    private double taxes;

    /**
     * Constructs an international flight with visa and tax attributes.
     * @throws InvalidInputException if {@code taxes} is negative, {@code NaN}, or infinite
     */
    public InternationalFlight(
            String flightId,
            String origin,
            String destination,
            LocalDateTime departureTime,
            LocalDateTime arrivalTime,
            double basePrice,
            Aircraft aircraft,
            Airline airline,
            boolean visaRequired,
            double taxes) {
        super(flightId, origin, destination, departureTime, arrivalTime, basePrice, aircraft, airline);
        this.visaRequired = visaRequired;
        this.taxes = validateTaxes(taxes);
    }

    /**
     * @return {@code true} if a visa is required
     */
    public boolean isVisaRequired() {
        return visaRequired;
    }

    /**
     * Updates whether a visa is required for this international route.
     */
    public void setVisaRequired(boolean visaRequired) {
        this.visaRequired = visaRequired;
    }

    /**
     * Returns the international taxes added to the base price.
    */
    public double getTaxes() {
        return taxes;
    }

    /**
     * Updates the international taxes added to the base price.
     * @throws InvalidInputException if {@code taxes} is negative, {@code NaN}, or infinite
     */
    public void setTaxes(double taxes) {
        this.taxes = validateTaxes(taxes);
    }

    /**
     * Validates that international taxes are finite and non-negative.
     * @throws InvalidInputException if {@code taxes} is negative, {@code NaN}, or infinite
     */
    private static double validateTaxes(double taxes) {
        if (Double.isNaN(taxes) || Double.isInfinite(taxes) || taxes < 0) {
            throw new InvalidInputException("International taxes cannot be negative.");
        }
        return taxes;
    }

    /*
     * Calculates the international flight price as base price plus international taxes.
     */
    @Override
    public double calculatePrice() {
        return getBasePrice() + taxes;
    }

    
    //Returns {@code "International"} as the flight type label.
    @Override
    public String getFlightType() {
        return "International";
    }

    /**
     * Matches standard flight attributes and also matches {@code "visa"} when a visa is required.
     *
     * @param keyword search keyword
     * @return {@code true} if this flight matches the keyword
     */
    @Override
    public boolean matches(String keyword) {
        if (super.matches(keyword)) {
            return true;
        }
        return visaRequired
                && keyword != null
                && keyword.trim().toLowerCase(Locale.ROOT).contains("visa");
    }

    /**
     * Appends visa requirement and international taxes to the base flight summary.
     *
     * @return formatted international flight summary
     */
    @Override
    public String toString() {
        return super.toString() + String.format(Locale.ROOT, " | Visa: %s | Taxes: %.2f", visaRequired ? "Yes" : "No", taxes);
    }
}
