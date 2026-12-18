package airline.preview;

/**
 * Immutable airport metadata with geographic coordinates for map projection and stamps.
 */
public class Airport {
    private final String code;
    private final String city;
    private final String country;
    private final String countryCode;
    private final double latitude;
    private final double longitude;

    /**
     * Creates an airport record with IATA code, location labels, and geographic coordinates.
     */
    public Airport(
            String code,
            String city,
            String country,
            String countryCode,
            double latitude,
            double longitude) {
        this.code = code;
        this.city = city;
        this.country = country;
        this.countryCode = countryCode;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    /**
     * Returns the IATA airport code.
     */
    public String getCode() {
        return code;
    }

    /**
     * Returns the city served by this airport.
     */
    public String getCity() {
        return city;
    }

    /**
     * Returns the country name of this airport.
     */
    public String getCountry() {
        return country;
    }

    /**
     * Returns the ISO 3166-1 alpha-2 country code.
     */
    public String getCountryCode() {
        return countryCode;
    }

    /**
     * Returns the airport latitude in decimal degrees.
     */
    public double getLatitude() {
        return latitude;
    }

    /**
     * Returns the airport longitude in decimal degrees.
     */
    public double getLongitude() {
        return longitude;
    }

    /**
     * Formats this airport as {@code "CODE - City, Country"}.
     */
    @Override
    public String toString() {
        return code + " - " + city + ", " + country;
    }
}
