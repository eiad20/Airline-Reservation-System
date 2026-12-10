package airline.flights;

import java.time.LocalDateTime;

/**
 * Represents a domestic flight operating within a single country.
 */
public class DomesticFlight extends Flight {

    //Constructs a domestic flight.
    public DomesticFlight(
            String flightId,
            String origin,
            String destination,
            LocalDateTime departureTime,
            LocalDateTime arrivalTime,
            double basePrice,
            Aircraft aircraft,
            Airline airline) {
        super(flightId, origin, destination, departureTime, arrivalTime, basePrice, aircraft, airline);
    }

    
    //Returns the domestic flight price, equal to the base price. 
    @Override
    public double calculatePrice() {
        return getBasePrice();
    }

    /**
     * Returns {@code "Domestic"} as the flight type label.
     */
    @Override
    public String getFlightType() {
        return "Domestic";
    }
}
