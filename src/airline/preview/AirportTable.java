package airline.preview;

import java.util.List;

/**
 * Static lookup table of supported world airports shared by the radar and passport stamps.
 */
public final class AirportTable {

    private static final List<Airport> AIRPORTS = List.of(
            new Airport("CAI", "Cairo", "Egypt", "EG", 30.1219, 31.4056),
            new Airport("SSH", "Sharm El Sheikh", "Egypt", "EG", 27.9773, 34.3950),
            new Airport("DXB", "Dubai", "UAE", "AE", 25.2532, 55.3657),
            new Airport("DOH", "Doha", "Qatar", "QA", 25.2731, 51.6081),
            new Airport("RUH", "Riyadh", "Saudi Arabia", "SA", 24.9576, 46.6988),
            new Airport("JED", "Jeddah", "Saudi Arabia", "SA", 21.6796, 39.1565),
            new Airport("IST", "Istanbul", "Turkey", "TR", 41.2753, 28.7519),
            new Airport("LHR", "London", "United Kingdom", "GB", 51.4700, -0.4543),
            new Airport("CDG", "Paris", "France", "FR", 49.0097, 2.5479),
            new Airport("FRA", "Frankfurt", "Germany", "DE", 50.0379, 8.5622),
            new Airport("MAD", "Madrid", "Spain", "ES", 40.4936, -3.5668),
            new Airport("FCO", "Rome", "Italy", "IT", 41.8003, 12.2389),
            new Airport("AMS", "Amsterdam", "Netherlands", "NL", 52.3105, 4.7683),
            new Airport("JFK", "New York", "United States", "US", 40.6413, -73.7781),
            new Airport("LAX", "Los Angeles", "United States", "US", 33.9416, -118.4085),
            new Airport("YYZ", "Toronto", "Canada", "CA", 43.6777, -79.6248),
            new Airport("GRU", "Sao Paulo", "Brazil", "BR", -23.4356, -46.4731),
            new Airport("JNB", "Johannesburg", "South Africa", "ZA", -26.1367, 28.2411),
            new Airport("NBO", "Nairobi", "Kenya", "KE", -1.3192, 36.9278),
            new Airport("DEL", "Delhi", "India", "IN", 28.5562, 77.1000),
            new Airport("SIN", "Singapore", "Singapore", "SG", 1.3644, 103.9915),
            new Airport("NRT", "Tokyo", "Japan", "JP", 35.7720, 140.3929),
            new Airport("SYD", "Sydney", "Australia", "AU", -33.9399, 151.1753)
    );

    private AirportTable() {
    }

    /**
     * Returns an immutable list of all airports in the table.
     */
    public static List<Airport> all() {
        return AIRPORTS;
    }

    /**
     * Finds an airport by its IATA code (case-insensitive), or returns {@code null} if absent.
     */
    public static Airport findByCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String needle = code.trim();
        for (Airport airport : AIRPORTS) {
            if (airport.getCode().equalsIgnoreCase(needle)) {
                return airport;
            }
        }
        return null;
    }

    /**
     * Finds an airport by city name (case-insensitive), or returns {@code null} if absent.
     */
    public static Airport findByCity(String city) {
        if (city == null || city.isBlank()) {
            return null;
        }
        String needle = city.trim();
        for (Airport airport : AIRPORTS) {
            if (airport.getCity().equalsIgnoreCase(needle)) {
                return airport;
            }
        }
        return null;
    }

    /**
     * Resolves an airport by IATA code first, then by city name, returning {@code null} if unmatched.
     */
    public static Airport resolve(String text) {
        Airport byCode = findByCode(text);
        return byCode != null ? byCode : findByCity(text);
    }
}
