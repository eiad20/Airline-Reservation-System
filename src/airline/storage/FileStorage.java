package airline.storage;

import airline.ReservationSystem;
import airline.booking.Booking;
import airline.booking.BookingStatus;
import airline.booking.Seat;
import airline.exceptions.AirlineException;
import airline.exceptions.FlightNotFoundException;
import airline.exceptions.InvalidInputException;
import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.CharterFlight;
import airline.flights.DomesticFlight;
import airline.flights.Flight;
import airline.flights.InternationalFlight;
import airline.payment.CashPayment;
import airline.payment.CreditCardPayment;
import airline.payment.Payment;
import airline.payment.PaymentStatus;
import airline.payment.PricingService;
import airline.payment.WalletPayment;
import airline.users.Admin;
import airline.users.FrequentFlyer;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import airline.users.VIPPassenger;
import airline.util.IdGenerator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// saves and loads flights, users, bookings, and payments using four csv files through CsvUtil
public class FileStorage {
    private static final String FLIGHTS_FILE = "flights.csv";
    private static final String USERS_FILE = "users.csv";
    private static final String BOOKINGS_FILE = "bookings.csv";
    private static final String PAYMENTS_FILE = "payments.csv";

    private static final String FLIGHTS_HEADER = CsvUtil.writeLine(
            "type", "flightId", "origin", "destination", "departureTime", "arrivalTime",
            "basePrice", "aircraftModel", "seatCapacity", "seatsPerRow",
            "airlineName", "airlineCode", "visaRequired", "taxes", "fixedPrice", "minPassengers");

    private static final String USERS_HEADER = CsvUtil.writeLine(
            "role", "id", "name", "email", "phone", "passwordHash",
            "passport", "nationality", "walletBalance", "miles", "extraBaggageKg");

    private static final String BOOKINGS_HEADER = CsvUtil.writeLine(
            "bookingId", "passengerId", "flightId", "seatNumber", "status", "createdAt", "paymentId");

    private static final String PAYMENTS_HEADER = CsvUtil.writeLine(
            "type", "paymentId", "bookingId", "amount", "status", "payerId", "cardNumber", "expiry");

    private final Path dataDir;

    public FileStorage() {
        this(Path.of("data"));
    }

    public FileStorage(String dataDir) {
        if (dataDir == null || dataDir.isBlank()) {
            throw new InvalidInputException("Data directory cannot be empty.");
        }
        this.dataDir = Path.of(dataDir.trim());
    }

    public FileStorage(Path dataDir) {
        if (dataDir == null) {
            throw new InvalidInputException("Data directory cannot be null.");
        }
        this.dataDir = dataDir;
    }

    public Path getDataDir() {
        return dataDir;
    }

    // writes all four csv files inside dataDir using getters from the four managers
    public void saveAll(ReservationSystem rs) {
        if (rs == null) {
            throw new InvalidInputException("ReservationSystem cannot be null.");
        }
        try {
            Files.createDirectories(dataDir);
            saveFlights(rs);
            saveUsers(rs);
            saveBookings(rs);
            savePayments(rs);
        } catch (IOException e) {
            throw new InvalidInputException("Failed to save data to " + dataDir + ": " + e.getMessage());
        }
    }

    // loads in strict contract order: flights -> users -> bookings -> payments and observes every id
    public void loadAll(ReservationSystem rs) {
        if (rs == null) {
            throw new InvalidInputException("ReservationSystem cannot be null.");
        }
        // missing folder just means a fresh empty start so we never create directories or crash on load
        if (!Files.isDirectory(dataDir)) {
            return;
        }
        loadFlights(rs, null);
        loadUsers(rs, null);
        loadBookings(rs, null);
        loadPayments(rs, null);
    }

    /**
     * Resilient startup loader: loads all valid rows across all four CSVs and skips only corrupt rows
     * instead of wiping the entire dataset on a single bad line. Returns warning messages for skipped rows.
     */
    public List<String> loadAllLenient(ReservationSystem rs) {
        if (rs == null) {
            throw new InvalidInputException("ReservationSystem cannot be null.");
        }
        List<String> warnings = new ArrayList<>();
        if (!Files.isDirectory(dataDir)) {
            return warnings;
        }
        loadFlights(rs, warnings);
        loadUsers(rs, warnings);
        loadBookings(rs, warnings);
        loadPayments(rs, warnings);
        return warnings;
    }

    /**
     * Copies any existing CSV files in {@code dataDir} into a timestamped {@code backup-*} subfolder
     * so corrupted or unparseable data is never silently overwritten.
     *
     * @return the backup directory path, or {@code null} if no CSV files existed
     */
    public Path backupExistingCsvs() throws IOException {
        if (!Files.isDirectory(dataDir)) {
            return null;
        }
        List<String> names = List.of(FLIGHTS_FILE, USERS_FILE, BOOKINGS_FILE, PAYMENTS_FILE);
        List<Path> existing = new ArrayList<>();
        for (String name : names) {
            Path p = dataDir.resolve(name);
            if (Files.isRegularFile(p)) {
                existing.add(p);
            }
        }
        if (existing.isEmpty()) {
            return null;
        }
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path backupDir = dataDir.resolve("backup-" + stamp);
        Files.createDirectories(backupDir);
        for (Path src : existing) {
            Files.copy(src, backupDir.resolve(src.getFileName()), StandardCopyOption.REPLACE_EXISTING);
        }
        return backupDir;
    }

    private void saveFlights(ReservationSystem rs) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(FLIGHTS_HEADER);
        for (Flight f : rs.getFlightManager().getAllFlights()) {
            String type = f.getFlightType().trim().toUpperCase(Locale.ROOT);
            String visaRequired = "false";
            String taxes = "0.0";
            String fixedPrice = "0.0";
            String minPassengers = "0";

            if (f instanceof InternationalFlight intl) {
                visaRequired = String.valueOf(intl.isVisaRequired());
                taxes = String.valueOf(intl.getTaxes());
            } else if (f instanceof CharterFlight charter) {
                fixedPrice = String.valueOf(charter.getFixedPrice());
                minPassengers = String.valueOf(charter.getMinPassengers());
            }

            lines.add(CsvUtil.writeLine(
                    type,
                    f.getFlightId(),
                    f.getOrigin(),
                    f.getDestination(),
                    f.getDepartureTime().toString(),
                    f.getArrivalTime().toString(),
                    String.valueOf(f.getBasePrice()),
                    f.getAircraft().getModel(),
                    String.valueOf(f.getAircraft().getSeatCapacity()),
                    String.valueOf(f.getAircraft().getSeatsPerRow()),
                    f.getAirline().getName(),
                    f.getAirline().getCode(),
                    visaRequired,
                    taxes,
                    fixedPrice,
                    minPassengers));
        }
        writeLines(dataDir.resolve(FLIGHTS_FILE), lines);
    }

    private void saveUsers(ReservationSystem rs) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(USERS_HEADER);
        // uses getAllUsers so admins are saved alongside passengers
        for (Person person : rs.getUserManager().getAllUsers()) {
            String role = person.getRole().trim().toUpperCase(Locale.ROOT);
            String passport = "";
            String nationality = "";
            String walletBalance = "0.0";
            String miles = "0";
            String extraBaggage = "0";

            if (person instanceof Passenger p) {
                passport = p.getPassport();
                nationality = p.getNationality();
                walletBalance = String.valueOf(PricingService.round2(p.getWalletBalance()));
            }
            if (person instanceof FrequentFlyer ff) {
                miles = String.valueOf(ff.getMiles());
            } else if (person instanceof VIPPassenger vip) {
                extraBaggage = String.valueOf(vip.getExtraBaggage());
            }

            lines.add(CsvUtil.writeLine(
                    role,
                    person.getId(),
                    person.getName(),
                    person.getEmail(),
                    person.getPhone(),
                    person.getPasswordHash(),
                    passport,
                    nationality,
                    walletBalance,
                    miles,
                    extraBaggage));
        }
        writeLines(dataDir.resolve(USERS_FILE), lines);
    }

    private void saveBookings(ReservationSystem rs) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(BOOKINGS_HEADER);
        for (Booking b : rs.getBookingManager().getAllBookings()) {
            lines.add(CsvUtil.writeLine(
                    b.getBookingId(),
                    b.getPassenger().getId(),
                    b.getFlight().getFlightId(),
                    b.getSeat().getSeatNumber(),
                    b.getStatus().name(),
                    b.getCreatedAt().toString(),
                    b.getPaymentId() == null ? "" : b.getPaymentId()));
        }
        writeLines(dataDir.resolve(BOOKINGS_FILE), lines);
    }

    private void savePayments(ReservationSystem rs) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(PAYMENTS_HEADER);
        for (Payment p : rs.getPaymentManager().getAllPayments()) {
            String cardNumber = "";
            String expiry = "";
            if (p instanceof CreditCardPayment card) {
                cardNumber = card.getCardNumber() == null ? "" : card.getCardNumber();
                expiry = card.getExpiry() == null ? "" : card.getExpiry();
            }
            lines.add(CsvUtil.writeLine(
                    p.getPaymentType().trim().toUpperCase(Locale.ROOT),
                    p.getPaymentId(),
                    p.getBookingId() == null ? "" : p.getBookingId(),
                    String.valueOf(PricingService.round2(p.getAmount())),
                    p.getStatus().name(),
                    p.getPayer().getId(),
                    cardNumber,
                    expiry));
        }
        writeLines(dataDir.resolve(PAYMENTS_FILE), lines);
    }

    private void loadFlights(ReservationSystem rs, List<String> warnings) {
        Path file = dataDir.resolve(FLIGHTS_FILE);
        List<String> lines = readLinesIfPresent(file);
        for (int i = 1; i < lines.size(); i++) {
            String raw = lines.get(i);
            if (raw.isBlank()) {
                continue;
            }
            try {
                List<String> cols = parseRow(file, i + 1, raw, 16);
                String type = cols.get(0).trim().toUpperCase(Locale.ROOT);
                String flightId = cols.get(1);
                observeIfPresent(flightId);
                String origin = cols.get(2);
                String destination = cols.get(3);
                LocalDateTime departure = LocalDateTime.parse(cols.get(4).trim());
                LocalDateTime arrival = LocalDateTime.parse(cols.get(5).trim());
                double basePrice = Double.parseDouble(cols.get(6).trim());
                Aircraft aircraft = new Aircraft(
                        cols.get(7),
                        Integer.parseInt(cols.get(8).trim()),
                        Integer.parseInt(cols.get(9).trim()));
                Airline airline = new Airline(cols.get(10), cols.get(11));

                Flight flight = switch (type) {
                    case "DOMESTIC" -> new DomesticFlight(
                            flightId, origin, destination, departure, arrival, basePrice, aircraft, airline);
                    case "INTERNATIONAL" -> new InternationalFlight(
                            flightId, origin, destination, departure, arrival, basePrice, aircraft, airline,
                            Boolean.parseBoolean(cols.get(12).trim()),
                            Double.parseDouble(cols.get(13).trim()));
                    case "CHARTER" -> new CharterFlight(
                            flightId, origin, destination, departure, arrival, basePrice, aircraft, airline,
                            Double.parseDouble(cols.get(14).trim()),
                            Integer.parseInt(cols.get(15).trim()));
                    default -> throw new InvalidInputException("Unknown flight type: " + type);
                };

                // replace existing id safely if reloading into a non-empty manager
                try {
                    rs.getFlightManager().removeFlight(flight.getFlightId());
                } catch (FlightNotFoundException ignored) {
                    // normal path on fresh load
                }
                rs.getFlightManager().addFlight(flight);
                IdGenerator.observe(flight.getFlightId());
            } catch (NumberFormatException | DateTimeParseException | InvalidInputException e) {
                handleCorruptRow(file, i + 1, e.getMessage(), warnings);
            }
        }
    }

    private void loadUsers(ReservationSystem rs, List<String> warnings) {
        Path file = dataDir.resolve(USERS_FILE);
        List<String> lines = readLinesIfPresent(file);
        for (int i = 1; i < lines.size(); i++) {
            String raw = lines.get(i);
            if (raw.isBlank()) {
                continue;
            }
            try {
                List<String> cols = parseRow(file, i + 1, raw, 11);
                String role = cols.get(0).trim().toUpperCase(Locale.ROOT);
                String id = cols.get(1);
                observeIfPresent(id);
                String name = cols.get(2);
                String email = cols.get(3);
                String phone = cols.get(4);
                String passwordHash = cols.get(5);
                String passport = cols.get(6);
                String nationality = cols.get(7);
                double walletBalance = Double.parseDouble(cols.get(8).trim());
                int miles = Integer.parseInt(cols.get(9).trim());
                int extraBaggage = Integer.parseInt(cols.get(10).trim());

                Person user = switch (role) {
                    case "ADMIN" -> new Admin(id, name, email, phone, passwordHash);
                    case "REGULAR" -> new RegularPassenger(
                            id, name, email, phone, passwordHash, passport, nationality, walletBalance);
                    case "FREQUENT" -> new FrequentFlyer(
                            id, name, email, phone, passwordHash, passport, nationality, walletBalance, miles);
                    case "VIP" -> new VIPPassenger(
                            id, name, email, phone, passwordHash, passport, nationality, walletBalance, extraBaggage);
                    default -> throw new InvalidInputException("Unknown user role: " + role);
                };

                rs.getUserManager().restoreUser(user);
                IdGenerator.observe(user.getId());
            } catch (NumberFormatException | InvalidInputException e) {
                handleCorruptRow(file, i + 1, e.getMessage(), warnings);
            }
        }
    }

    private void loadBookings(ReservationSystem rs, List<String> warnings) {
        Path file = dataDir.resolve(BOOKINGS_FILE);
        List<String> lines = readLinesIfPresent(file);
        for (int i = 1; i < lines.size(); i++) {
            String raw = lines.get(i);
            if (raw.isBlank()) {
                continue;
            }
            try {
                List<String> cols = parseRowRange(file, i + 1, raw, 6, 7);
                String bookingId = cols.get(0).trim();
                // observe immediately before lookups/parsing can fail so skipped rows never reuse an existing ID
                observeIfPresent(bookingId);
                String passengerId = cols.get(1).trim();
                String flightId = cols.get(2).trim();
                String seatNumber = cols.get(3).trim();
                BookingStatus status = BookingStatus.valueOf(cols.get(4).trim().toUpperCase(Locale.ROOT));
                LocalDateTime createdAt = LocalDateTime.parse(cols.get(5).trim());
                String paymentId = (cols.size() >= 7 && !cols.get(6).isBlank()) ? cols.get(6).trim() : null;

                // pending bookings never survive a restart per contract v2.1
                if (status == BookingStatus.PENDING) {
                    status = BookingStatus.CANCELLED;
                }

                Passenger passenger = rs.getUserManager().findById(passengerId);
                Flight flight = rs.getFlightManager().findById(flightId);
                // get the seat straight from the flight seat map so both share one Seat object
                Seat seat = rs.getBookingManager().getSeatMap(flightId).getSeat(seatNumber);

                Booking booking = new Booking(bookingId, passenger, flight, seat, status, createdAt, paymentId);
                rs.getBookingManager().restoreBooking(booking);
                passenger.addBookingId(bookingId);
                IdGenerator.observe(bookingId);
            } catch (AirlineException | IllegalArgumentException | DateTimeParseException e) {
                handleCorruptRow(file, i + 1, e.getMessage(), warnings);
            }
        }
    }

    private void loadPayments(ReservationSystem rs, List<String> warnings) {
        Path file = dataDir.resolve(PAYMENTS_FILE);
        List<String> lines = readLinesIfPresent(file);
        for (int i = 1; i < lines.size(); i++) {
            String raw = lines.get(i);
            if (raw.isBlank()) {
                continue;
            }
            try {
                List<String> cols = parseRow(file, i + 1, raw, 8);
                String type = cols.get(0).trim().toUpperCase(Locale.ROOT);
                String paymentId = cols.get(1).trim();
                String bookingId = cols.get(2).trim();
                observeIfPresent(paymentId);
                observeIfPresent(bookingId);
                double amount = PricingService.round2(Double.parseDouble(cols.get(3).trim()));
                PaymentStatus status = PaymentStatus.valueOf(cols.get(4).trim().toUpperCase(Locale.ROOT));
                String payerId = cols.get(5).trim();
                String cardNumber = cols.get(6);
                String expiry = cols.get(7);

                Passenger payer = rs.getUserManager().findById(payerId);

                Payment payment = switch (type) {
                    case "CARD" -> new CreditCardPayment(
                            paymentId, bookingId, amount, status, payer, cardNumber, expiry);
                    case "CASH" -> new CashPayment(paymentId, bookingId, amount, status, payer);
                    case "WALLET" -> new WalletPayment(paymentId, bookingId, amount, status, payer);
                    default -> throw new InvalidInputException("Unknown payment type: " + type);
                };

                rs.getPaymentManager().restorePayment(payment);
                IdGenerator.observe(paymentId);
            } catch (AirlineException | IllegalArgumentException e) {
                handleCorruptRow(file, i + 1, e.getMessage(), warnings);
            }
        }
    }

    private static void observeIfPresent(String id) {
        if (id != null && !id.isBlank()) {
            IdGenerator.observe(id.trim());
        }
    }

    private static void handleCorruptRow(Path file, int lineNumber, String reason, List<String> warnings) {
        InvalidInputException ex = corruptRow(file, lineNumber, reason);
        if (warnings == null) {
            throw ex;
        }
        warnings.add(ex.getMessage());
    }

    private static List<String> parseRowRange(
            Path file, int lineNumber, String rawLine, int minCols, int maxCols) {
        List<String> cols;
        try {
            cols = CsvUtil.parseLine(rawLine);
        } catch (InvalidInputException e) {
            throw corruptRow(file, lineNumber, e.getMessage());
        }
        if (cols.size() < minCols || cols.size() > maxCols) {
            throw corruptRow(file, lineNumber,
                    "Expected " + minCols + " to " + maxCols + " columns but found " + cols.size() + ".");
        }
        return cols;
    }

    private static void writeLines(Path file, List<String> lines) throws IOException {
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    private static List<String> readLinesIfPresent(Path file) {
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new InvalidInputException("Failed to read " + file.getFileName() + ": " + e.getMessage());
        }
    }

    private static List<String> parseRow(Path file, int lineNumber, String rawLine, int expectedCols) {
        List<String> cols;
        try {
            cols = CsvUtil.parseLine(rawLine);
        } catch (InvalidInputException e) {
            throw corruptRow(file, lineNumber, e.getMessage());
        }
        if (cols.size() != expectedCols) {
            throw corruptRow(file, lineNumber,
                    "Expected " + expectedCols + " columns but found " + cols.size() + ".");
        }
        return cols;
    }

    private static InvalidInputException corruptRow(Path file, int lineNumber, String reason) {
        return new InvalidInputException(
                "Corrupt CSV data in " + file.getFileName() + " at line " + lineNumber + ": " + reason);
    }
}
