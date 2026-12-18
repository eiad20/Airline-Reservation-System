package airline.preview;

import java.time.LocalDateTime;

/**
 * Minimal immutable travel record used to render a passport stamp without depending on Booking.
 */
public class StampRecord {
    private final String bookingId;
    private final String flightId;
    private final String originCode;
    private final String destCode;
    private final String country;
    private final String countryCode;
    private final LocalDateTime date;

    /**
     * Creates a stamp record for a single journey.
     */
    public StampRecord(
            String bookingId,
            String flightId,
            String originCode,
            String destCode,
            String country,
            String countryCode,
            LocalDateTime date) {
        this.bookingId = bookingId;
        this.flightId = flightId;
        this.originCode = originCode;
        this.destCode = destCode;
        this.country = country;
        this.countryCode = countryCode;
        this.date = date;
    }

    /**
     * Returns the booking ID used as the deterministic layout seed and sort key.
     */
    public String getBookingId() {
        return bookingId;
    }

    /**
     * Returns the flight ID associated with this journey.
     */
    public String getFlightId() {
        return flightId;
    }

    /**
     * Returns the origin IATA airport code.
     */
    public String getOriginCode() {
        return originCode;
    }

    /**
     * Returns the destination IATA airport code.
     */
    public String getDestCode() {
        return destCode;
    }

    /**
     * Returns the resolved destination country name.
     */
    public String getCountry() {
        return country;
    }

    /**
     * Returns the ISO 3166-1 alpha-2 country code of the destination.
     */
    public String getCountryCode() {
        return countryCode;
    }

    /**
     * Returns the travel date displayed on the passport stamp.
     */
    public LocalDateTime getDate() {
        return date;
    }
}
