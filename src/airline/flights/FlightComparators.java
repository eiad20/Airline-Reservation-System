package airline.flights;

import java.util.Comparator;

//Utility factory providing common {@link Comparator} implementations for sorting {@link Flight} objects.

public final class FlightComparators {

    
    //Prevents instantiation of this utility class. -> private constructor
    private FlightComparators() {

    }

    
     // Returns a comparator sorting flights by calculated price ascending, using flight ID as a tie-breaker.
        public static Comparator<Flight> byPrice() {
        return Comparator.comparingDouble(Flight::calculatePrice)
                .thenComparing(Flight::getFlightId, String.CASE_INSENSITIVE_ORDER);
    }

    // Returns a comparator sorting flights by departure date/time ascending, using flight ID as a tie-breaker.
    
    public static Comparator<Flight> byDeparture() {
        return Comparator.comparing(Flight::getDepartureTime)
                .thenComparing(Flight::getFlightId, String.CASE_INSENSITIVE_ORDER);
    }

    
    //Returns a comparator sorting flights by flight duration ascending, using flight ID as a tie-breaker.
    public static Comparator<Flight> byDuration() {
        return Comparator.comparing(Flight::getDuration)
                .thenComparing(Flight::getFlightId, String.CASE_INSENSITIVE_ORDER);
    }

   
    //Returns a comparator sorting flights alphabetically by destination, using departure time as a tie-breaker.
    
    public static Comparator<Flight> byDestination() {
        return Comparator.comparing(Flight::getDestination, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Flight::getDepartureTime);
    }
}
