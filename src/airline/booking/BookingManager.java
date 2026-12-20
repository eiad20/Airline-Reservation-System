package airline.booking;

import airline.exceptions.BookingNotFoundException;
import airline.exceptions.FlightNotFoundException;
import airline.exceptions.InvalidInputException;
import airline.exceptions.SeatNotAvailableException;
import airline.flights.Flight;
import airline.flights.FlightManager;
import airline.users.Passenger;
import airline.util.IdGenerator;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Manages flight seat maps, booking lifecycles, seat changes, deterministic tickets,
 * and pre-departure modification/cancellation cutoff enforcement.
 */
public class BookingManager {
    /**
     * Default period before departure after which confirmed bookings can no longer be cancelled
     * or have their seats changed (also blocks changes once the flight has departed or arrived).
     */
    public static final Duration DEFAULT_MODIFICATION_CUTOFF = Duration.ofHours(2);

    private final FlightManager flightManager;
    private final HashMap<String, Booking> bookings = new HashMap<>();
    private final HashMap<String, SeatMap> seatMaps = new HashMap<>();
    private final Duration modificationCutoff;
    private final Supplier<LocalDateTime> clock;

    /**
     * Creates a BookingManager with the default 2-hour pre-departure cutoff and system clock.
     */
    public BookingManager(FlightManager flightManager) {
        this(flightManager, DEFAULT_MODIFICATION_CUTOFF, LocalDateTime::now);
    }

    /**
     * Creates a BookingManager with a custom pre-departure modification cutoff.
     */
    public BookingManager(FlightManager flightManager, Duration modificationCutoff) {
        this(flightManager, modificationCutoff, LocalDateTime::now);
    }

    /**
     * Creates a BookingManager with a custom cutoff and injectable clock (for deterministic testing).
     */
    public BookingManager(
            FlightManager flightManager,
            Duration modificationCutoff,
            Supplier<LocalDateTime> clock) {
        if (flightManager == null) {
            throw new InvalidInputException("FlightManager cannot be null.");
        }
        if (modificationCutoff == null || modificationCutoff.isNegative()) {
            throw new InvalidInputException("Modification cutoff cannot be null or negative.");
        }
        if (clock == null) {
            throw new InvalidInputException("Clock supplier cannot be null.");
        }
        this.flightManager = flightManager;
        this.modificationCutoff = modificationCutoff;
        this.clock = clock;
    }

    /**
     * Returns the configured minimum lead time before departure required to cancel or change seats.
     */
    public Duration getModificationCutoff() {
        return modificationCutoff;
    }

    /**
     * Returns the seat map for {@code flightId}, building and caching it on first access.
     *
     * @throws FlightNotFoundException if {@code flightId} does not exist in {@link FlightManager}
     */
    public SeatMap getSeatMap(String flightId) throws FlightNotFoundException {
        String key = normalizeKey(flightId, "Flight ID");
        SeatMap existing = seatMaps.get(key);
        if (existing != null) {
            return existing;
        }
        Flight flight = flightManager.findById(flightId.trim());
        SeatMap created = new SeatMap(flight.getFlightId(), flight.getAircraft());
        seatMaps.put(key, created);
        return created;
    }

    /**
     * Creates a {@code PENDING} booking, reserves the seat on the flight's {@link SeatMap},
     * and records the booking ID on the passenger.
     *
     * @throws SeatNotAvailableException if the seat does not exist or is already reserved
     */
    public Booking createBooking(Passenger passenger, Flight flight, Seat seat)
            throws SeatNotAvailableException {
        if (passenger == null) {
            throw new InvalidInputException("Passenger cannot be null.");
        }
        if (flight == null) {
            throw new InvalidInputException("Flight cannot be null.");
        }
        if (seat == null) {
            throw new InvalidInputException("Seat cannot be null.");
        }
        LocalDateTime now = clock.get();
        if (!now.isBefore(flight.getArrivalTime())) {
            throw new InvalidInputException(
                    "Cannot book flight " + flight.getFlightId() + ": the flight has already arrived.");
        }
        if (!now.isBefore(flight.getDepartureTime())) {
            throw new InvalidInputException(
                    "Cannot book flight " + flight.getFlightId() + ": the flight has already departed.");
        }
        SeatMap seatMap = getOrCreateSeatMap(flight);
        Seat canonicalSeat = seatMap.getSeat(seat.getSeatNumber());
        seatMap.reserve(canonicalSeat.getSeatNumber());

        String bookingId = IdGenerator.next("BK", 4001);
        Booking booking = new Booking(
                bookingId,
                passenger,
                flight,
                canonicalSeat,
                BookingStatus.PENDING,
                clock.get()
        );
        bookings.put(normalizeKey(bookingId, "Booking ID"), booking);
        passenger.addBookingId(bookingId);
        return booking;
    }

    /**
     * Transitions a {@code PENDING} booking to {@code CONFIRMED}, stores its payment ID,
     * and returns its deterministically derived {@link Ticket}.
     *
     * @throws BookingNotFoundException if the booking does not exist or is already cancelled/confirmed
     */
    public Ticket confirmBooking(String bookingId, String paymentId) throws BookingNotFoundException {
        Booking booking = findBookingById(bookingId);
        if (paymentId == null || paymentId.isBlank()) {
            throw new InvalidInputException("Payment ID cannot be blank.");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingNotFoundException(
                    booking.getBookingId(),
                    "Cannot confirm cancelled booking: " + booking.getBookingId());
        }
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            throw new BookingNotFoundException(
                    booking.getBookingId(),
                    "Booking " + booking.getBookingId() + " is already confirmed.");
        }
        booking.setPaymentId(paymentId);
        booking.setStatus(BookingStatus.CONFIRMED);
        return new Ticket(Ticket.deriveTicketId(booking.getBookingId()), booking);
    }

    /**
     * Cancels a booking and releases its reserved seat.
     * Confirmed bookings cannot be cancelled once the flight is within the pre-departure cutoff margin
     * or has already departed/arrived. Unpaid {@code PENDING} reservations may still be released during rollback.
     *
     * @throws BookingNotFoundException if the booking does not exist or is already cancelled
     * @throws InvalidInputException    if cancelling a confirmed booking violates the pre-departure cutoff
     */
    public void cancelBooking(String bookingId) throws BookingNotFoundException {
        Booking booking = findBookingById(bookingId);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingNotFoundException(
                    booking.getBookingId(),
                    "Booking " + booking.getBookingId() + " is already cancelled.");
        }
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            ensureModificationAllowed(booking, "cancel");
        }
        SeatMap seatMap = getOrCreateSeatMap(booking.getFlight());
        seatMap.release(booking.getSeat().getSeatNumber());
        booking.setStatus(BookingStatus.CANCELLED);
    }

    /**
     * Moves an active booking to a different available seat on the same flight.
     * Rejected if the flight has already departed/arrived or is within the pre-departure cutoff margin.
     * The new seat is reserved before releasing the old seat so a failed change never loses the current seat.
     *
     * @throws BookingNotFoundException  if the booking does not exist or is cancelled
     * @throws SeatNotAvailableException if the target seat does not exist or is already occupied
     * @throws InvalidInputException     if changing seats violates the pre-departure cutoff
     */
    public void changeSeat(String bookingId, String newSeatNumber)
            throws BookingNotFoundException, SeatNotAvailableException {
        Booking booking = findBookingById(bookingId);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingNotFoundException(
                    booking.getBookingId(),
                    "Cannot change seat for cancelled booking: " + booking.getBookingId());
        }
        ensureModificationAllowed(booking, "change seat for");

        SeatMap seatMap = getOrCreateSeatMap(booking.getFlight());
        Seat newSeat = seatMap.getSeat(newSeatNumber);
        Seat oldSeat = booking.getSeat();
        if (oldSeat.getSeatNumber().equalsIgnoreCase(newSeat.getSeatNumber())) {
            return;
        }
        if (!oldSeat.getSeatClass().equalsIgnoreCase(newSeat.getSeatClass())) {
            throw new InvalidInputException(
                    "Cannot change seat across cabin classes (" + oldSeat.getSeatClass()
                            + " to " + newSeat.getSeatClass()
                            + "). Please cancel and rebook to switch cabin classes.");
        }
        seatMap.reserve(newSeat.getSeatNumber());
        seatMap.release(oldSeat.getSeatNumber());
        booking.setSeat(newSeat);
    }

    /**
     * Finds a booking by its unique ID (case-insensitive).
     *
     * @throws BookingNotFoundException if no booking exists with the given ID
     */
    public Booking findBookingById(String bookingId) throws BookingNotFoundException {
        String key = normalizeKey(bookingId, "Booking ID");
        Booking booking = bookings.get(key);
        if (booking == null) {
            throw new BookingNotFoundException(bookingId.trim());
        }
        return booking;
    }

    /**
     * Returns all bookings belonging to {@code passengerId}, or an empty list if none match.
     */
    public List<Booking> getBookingsByPassenger(String passengerId) {
        List<Booking> result = new ArrayList<>();
        if (passengerId == null || passengerId.isBlank()) {
            return result;
        }
        String target = passengerId.trim();
        for (Booking booking : bookings.values()) {
            if (booking.getPassenger().getId().equalsIgnoreCase(target)) {
                result.add(booking);
            }
        }
        return result;
    }

    /**
     * Returns a defensive copy of all bookings for persistence and administration.
     */
    public List<Booking> getAllBookings() {
        return new ArrayList<>(bookings.values());
    }

    /**
     * Counts confirmed passengers currently booked on {@code flightId}.
     */
    public int getConfirmedPassengerCount(String flightId) {
        if (flightId == null || flightId.isBlank()) {
            return 0;
        }
        int count = 0;
        String target = flightId.trim();
        for (Booking b : bookings.values()) {
            if (b.getStatus() == BookingStatus.CONFIRMED
                    && b.getFlight() != null
                    && b.getFlight().getFlightId().equalsIgnoreCase(target)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Returns {@code true} if {@code flight} is not a charter flight, or if its confirmed passenger
     * count meets or exceeds {@link airline.flights.CharterFlight#getMinPassengers()}.
     */
    public boolean meetsCharterMinimum(Flight flight) {
        if (!(flight instanceof airline.flights.CharterFlight charter)) {
            return true;
        }
        return getConfirmedPassengerCount(flight.getFlightId()) >= charter.getMinPassengers();
    }

    /**
     * Rebuilds a {@link Ticket} deterministically for a {@code CONFIRMED} booking.
     *
     * @throws BookingNotFoundException if the booking does not exist or is not {@code CONFIRMED}
     */
    public Ticket getTicket(String bookingId) throws BookingNotFoundException {
        Booking booking = findBookingById(bookingId);
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BookingNotFoundException(booking.getBookingId());
        }
        return new Ticket(Ticket.deriveTicketId(booking.getBookingId()), booking);
    }

    /**
     * Inserts a persisted booking without validation or cutoff checks (for {@code FileStorage.loadAll}).
     * Reserves the booking's seat only when its status is {@code CONFIRMED}.
     */
    public void restoreBooking(Booking booking) {
        if (booking == null) {
            throw new InvalidInputException("Booking cannot be null.");
        }
        bookings.put(normalizeKey(booking.getBookingId(), "Booking ID"), booking);
        SeatMap seatMap = getOrCreateSeatMap(booking.getFlight());
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            String seatNumber = booking.getSeat().getSeatNumber();
            try {
                Seat mapSeat = seatMap.getSeat(seatNumber);
                if (mapSeat.isAvailable()) {
                    seatMap.reserve(seatNumber);
                }
            } catch (SeatNotAvailableException ignored) {
                // Seat not present in reconstructed map; keep restored booking record intact.
            }
        }
    }

    /**
     * Returns {@code true} if the booking is active and outside the pre-departure cutoff margin.
     */
    public boolean canModifyOrCancel(Booking booking) {
        return getModificationRestriction(booking, "modify") == null;
    }

    /**
     * Returns a user-facing reason if {@code booking} cannot currently be changed/cancelled,
     * or {@code null} when modification is permitted.
     */
    public String getModificationRestriction(Booking booking, String action) {
        if (booking == null) {
            return "Booking cannot be null.";
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return "Booking " + booking.getBookingId() + " is already cancelled.";
        }
        LocalDateTime now = clock.get();
        LocalDateTime departure = booking.getFlight().getDepartureTime();
        LocalDateTime arrival = booking.getFlight().getArrivalTime();

        if (!now.isBefore(arrival)) {
            return "Cannot " + action + " booking " + booking.getBookingId()
                    + ": the flight has already arrived.";
        }
        if (!now.isBefore(departure)) {
            return "Cannot " + action + " booking " + booking.getBookingId()
                    + ": the flight has already departed (you cannot change seats or cancel once on board).";
        }
        LocalDateTime cutoffTime = departure.minus(modificationCutoff);
        if (!now.isBefore(cutoffTime)) {
            return "Cannot " + action + " booking " + booking.getBookingId()
                    + ": changes and cancellations must be made at least "
                    + formatCutoff(modificationCutoff) + " before departure.";
        }
        return null;
    }

    private void ensureModificationAllowed(Booking booking, String action) {
        String restriction = getModificationRestriction(booking, action);
        if (restriction != null) {
            throw new InvalidInputException(restriction);
        }
    }

    private SeatMap getOrCreateSeatMap(Flight flight) {
        String key = normalizeKey(flight.getFlightId(), "Flight ID");
        SeatMap existing = seatMaps.get(key);
        if (existing != null) {
            return existing;
        }
        SeatMap created = new SeatMap(flight.getFlightId(), flight.getAircraft());
        seatMaps.put(key, created);
        return created;
    }

    private static String normalizeKey(String id, String fieldName) {
        if (id == null || id.isBlank()) {
            throw new InvalidInputException(fieldName + " cannot be blank.");
        }
        return id.trim().toUpperCase(Locale.ROOT);
    }

    private static String formatCutoff(Duration cutoff) {
        long totalMinutes = cutoff.toMinutes();
        if (totalMinutes % 60 == 0) {
            long hours = totalMinutes / 60;
            return hours == 1 ? "1 hour" : hours + " hours";
        }
        if (totalMinutes < 60) {
            return totalMinutes == 1 ? "1 minute" : totalMinutes + " minutes";
        }
        long hours = totalMinutes / 60;
        long mins = totalMinutes % 60;
        return hours + "h " + mins + "m";
    }
}
