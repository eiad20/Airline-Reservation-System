package airline.preview;

import airline.users.Passenger;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Hardcoded stub stamp source for previewing the passport stamps page before Module 3 lands.
 * Replace with {@code BookingStampSource} once M3's {@code BookingManager} is available.
 */
public class StubStampSource implements StampSource {

    /**
     * Returns 6 stub journeys across 5 countries (United States repeated twice to demonstrate deduplication).
     */
    @Override
    public List<StampRecord> stampsFor(Passenger passenger) {
        if (passenger == null) {
            return Collections.emptyList();
        }
        LocalDateTime now = LocalDateTime.now();
        List<StampRecord> records = new ArrayList<>();
        records.add(build("BK-4001", "FL-1001", "CAI", "LHR", now.minusDays(320)));
        records.add(build("BK-4002", "FL-1002", "CAI", "DXB", now.minusDays(250)));
        records.add(build("BK-4003", "FL-1003", "DXB", "NRT", now.minusDays(190)));
        records.add(build("BK-4004", "FL-1004", "CAI", "CDG", now.minusDays(120)));
        records.add(build("BK-4005", "FL-1005", "LHR", "JFK", now.minusDays(65)));
        records.add(build("BK-4006", "FL-1006", "NRT", "LAX", now.minusDays(20)));
        records.add(new StampRecord("BK-4007", "FL-1011", "CAI", "SVO", "Russia", "RU", now.minusDays(10)));
        return Collections.unmodifiableList(records);
    }

    private static StampRecord build(
            String bookingId,
            String flightId,
            String originCode,
            String destCode,
            LocalDateTime date) {
        Airport dest = AirportTable.findByCode(destCode);
        String country = dest != null ? dest.getCountry() : destCode;
        String countryCode = dest != null ? dest.getCountryCode() : "";
        return new StampRecord(bookingId, flightId, originCode, destCode, country, countryCode, date);
    }
}
