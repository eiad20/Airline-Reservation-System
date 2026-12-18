package airline.preview;

import airline.users.Passenger;
import java.util.List;

/**
 * Supplies travel stamp records for a passenger without coupling the UI to the booking module.
 */
public interface StampSource {

    /**
     * Returns all stamp records for the given passenger, or an empty list if none exist.
     */
    List<StampRecord> stampsFor(Passenger passenger);
}
