package airline.booking;

import airline.exceptions.InvalidInputException;
import airline.exceptions.SeatNotAvailableException;
import airline.flights.Aircraft;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Single source of truth for a flight's cabin seats and their availability.
 * Only {@code SeatMap} mutates {@link Seat#setAvailable(boolean)} through {@link #reserve(String)} and {@link #release(String)}.
 */
public class SeatMap {
    private final String flightId;
    private final int seatsPerRow;
    private final int rowCount;
    private final List<Seat> seats = new ArrayList<>();
    private final Map<String, Seat> seatsByNumber = new LinkedHashMap<>();

    /**
     * Builds a seat map from an aircraft configuration using the Shared Contract v2.1 seat creation rule:
     * rows = ceil(capacity / seatsPerRow); if rows &lt; 3 all seats are Economy; otherwise
     * firstRows = max(1, rows / 10) and businessRows = max(1, rows * 2 / 10).
     */
    public SeatMap(String flightId, Aircraft aircraft) {
        if (flightId == null || flightId.isBlank()) {
            throw new InvalidInputException("Flight ID cannot be blank.");
        }
        if (aircraft == null) {
            throw new InvalidInputException("Aircraft cannot be null.");
        }
        int capacity = aircraft.getSeatCapacity();
        int perRow = aircraft.getSeatsPerRow();
        if (capacity <= 0 || perRow <= 0) {
            throw new InvalidInputException("Aircraft capacity and seats per row must be positive.");
        }
        if (perRow > 26) {
            throw new InvalidInputException("Seats per row cannot exceed 26 (A-Z).");
        }

        this.flightId = flightId.trim();
        this.seatsPerRow = perRow;
        this.rowCount = (int) Math.ceil((double) capacity / perRow);

        int firstRows = rowCount < 3 ? 0 : Math.max(1, rowCount / 10);
        int businessRows = rowCount < 3 ? 0 : Math.max(1, (rowCount * 2) / 10);

        int created = 0;
        for (int row = 1; row <= rowCount && created < capacity; row++) {
            for (int col = 0; col < perRow && created < capacity; col++) {
                String seatNumber = row + String.valueOf((char) ('A' + col));
                Seat seat;
                if (row <= firstRows) {
                    seat = new FirstClassSeat(seatNumber);
                } else if (row <= firstRows + businessRows) {
                    seat = new BusinessSeat(seatNumber);
                } else {
                    seat = new EconomySeat(seatNumber);
                }
                seats.add(seat);
                seatsByNumber.put(seat.getSeatNumber(), seat);
                created++;
            }
        }
    }

    /**
     * Full-args constructor for custom seat layouts or testing.
     */
    public SeatMap(String flightId, List<Seat> seats) {
        if (flightId == null || flightId.isBlank()) {
            throw new InvalidInputException("Flight ID cannot be blank.");
        }
        if (seats == null || seats.isEmpty()) {
            throw new InvalidInputException("Seat list cannot be null or empty.");
        }
        this.flightId = flightId.trim();
        int maxRow = 0;
        int maxCol = 0;
        for (Seat seat : seats) {
            if (seat == null) {
                throw new InvalidInputException("Seat list cannot contain null entries.");
            }
            if (seatsByNumber.containsKey(seat.getSeatNumber())) {
                throw new InvalidInputException("Duplicate seat number in seat map: " + seat.getSeatNumber());
            }
            this.seats.add(seat);
            this.seatsByNumber.put(seat.getSeatNumber(), seat);
            int row = parseRow(seat.getSeatNumber());
            int col = parseColumnIndex(seat.getSeatNumber()) + 1;
            if (row > maxRow) {
                maxRow = row;
            }
            if (col > maxCol) {
                maxCol = col;
            }
        }
        this.rowCount = Math.max(1, maxRow);
        this.seatsPerRow = Math.max(1, maxCol);
    }

    /**
     * Returns the flight ID this seat map belongs to.
     */
    public String getFlightId() {
        return flightId;
    }

    /**
     * Returns the configured number of seats per row.
     */
    public int getSeatsPerRow() {
        return seatsPerRow;
    }

    /**
     * Returns the total number of cabin rows.
     */
    public int getRowCount() {
        return rowCount;
    }

    /**
     * Returns a defensive copy of all seats in cabin order (both available and occupied).
     */
    public List<Seat> getAllSeats() {
        return new ArrayList<>(seats);
    }

    /**
     * Returns a defensive copy of all currently available seats.
     */
    public List<Seat> getAvailableSeats() {
        List<Seat> available = new ArrayList<>();
        for (Seat seat : seats) {
            if (seat.isAvailable()) {
                available.add(seat);
            }
        }
        return available;
    }

    /**
     * Returns the total number of seats in this seat map.
     */
    public int getTotalCount() {
        return seats.size();
    }

    /**
     * Returns the count of currently unreserved seats.
     */
    public int getAvailableCount() {
        int count = 0;
        for (Seat seat : seats) {
            if (seat.isAvailable()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Looks up a seat by seat number (case-insensitive).
     *
     * @throws SeatNotAvailableException if {@code seatNumber} is blank or does not exist on this flight
     */
    public Seat getSeat(String seatNumber) throws SeatNotAvailableException {
        if (seatNumber == null || seatNumber.isBlank()) {
            throw new SeatNotAvailableException(String.valueOf(seatNumber), "Seat number cannot be blank.");
        }
        String key = seatNumber.trim().toUpperCase(Locale.ROOT);
        Seat seat = seatsByNumber.get(key);
        if (seat == null) {
            throw new SeatNotAvailableException(key);
        }
        return seat;
    }

    /**
     * Marks the specified seat as unavailable.
     *
     * @throws SeatNotAvailableException if the seat does not exist or is already reserved
     */
    public void reserve(String seatNumber) throws SeatNotAvailableException {
        Seat seat = getSeat(seatNumber);
        if (!seat.isAvailable()) {
            throw new SeatNotAvailableException(seat.getSeatNumber());
        }
        seat.setAvailable(false);
    }

    /**
     * Marks the specified seat as available if it exists on this map.
     */
    public void release(String seatNumber) {
        if (seatNumber == null || seatNumber.isBlank()) {
            return;
        }
        Seat seat = seatsByNumber.get(seatNumber.trim().toUpperCase(Locale.ROOT));
        if (seat != null) {
            seat.setAvailable(true);
        }
    }

    /**
     * Prints a summary of this seat map and cabin occupancy to standard output.
     */
    public void displayInfo() {
        System.out.println(this);
    }

    @Override
    public String toString() {
        return String.format(
                Locale.ROOT,
                "SeatMap[%s | %d/%d available | %d rows x %d seats/row]",
                flightId,
                getAvailableCount(),
                getTotalCount(),
                rowCount,
                seatsPerRow);
    }

    static int parseRow(String seatNumber) {
        if (seatNumber == null) {
            return 0;
        }
        int i = 0;
        while (i < seatNumber.length() && Character.isDigit(seatNumber.charAt(i))) {
            i++;
        }
        if (i == 0) {
            return 0;
        }
        try {
            return Integer.parseInt(seatNumber.substring(0, i));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static int parseColumnIndex(String seatNumber) {
        if (seatNumber == null || seatNumber.isEmpty()) {
            return 0;
        }
        char last = Character.toUpperCase(seatNumber.charAt(seatNumber.length() - 1));
        return (last >= 'A' && last <= 'Z') ? (last - 'A') : 0;
    }
}
