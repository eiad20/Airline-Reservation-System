package airline.booking;

import airline.exceptions.InvalidInputException;
import airline.exceptions.SeatNotAvailableException;
import airline.flights.Aircraft;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeatMapTest {

    @Test
    void seatMap_contractExample180Seats6PerRow_createsExactCabinRanges() throws SeatNotAvailableException {
        SeatMap map = new SeatMap("FL-1001", new Aircraft("Airbus A320", 180, 6));

        assertEquals(30, map.getRowCount());
        assertEquals(6, map.getSeatsPerRow());
        assertEquals(180, map.getTotalCount());
        assertEquals(180, map.getAvailableCount());

        // Rows 1-3: First (18 seats)
        assertInstanceOf(FirstClassSeat.class, map.getSeat("1A"));
        assertInstanceOf(FirstClassSeat.class, map.getSeat("3F"));

        // Rows 4-9: Business (36 seats)
        assertInstanceOf(BusinessSeat.class, map.getSeat("4A"));
        assertInstanceOf(BusinessSeat.class, map.getSeat("9F"));

        // Rows 10-30: Economy (126 seats)
        assertInstanceOf(EconomySeat.class, map.getSeat("10A"));
        assertInstanceOf(EconomySeat.class, map.getSeat("30F"));
    }

    @Test
    void seatMap_smallAircraftUnder3Rows_allSeatsAreEconomy() throws SeatNotAvailableException {
        SeatMap map = new SeatMap("FL-1002", new Aircraft("Cessna SkyCourier", 7, 4));

        assertEquals(2, map.getRowCount());
        assertEquals(7, map.getTotalCount());
        for (Seat s : map.getAllSeats()) {
            assertInstanceOf(EconomySeat.class, s);
        }
        assertNotNull(map.getSeat("2C"));
        assertThrows(SeatNotAvailableException.class, () -> map.getSeat("2D"));
    }

    @Test
    void reserveAndRelease_enforceSingleSourceOfTruth() throws SeatNotAvailableException {
        SeatMap map = new SeatMap("FL-1003", new Aircraft("Embraer E175", 12, 4));

        Seat seat = map.getSeat("1a");
        assertTrue(seat.isAvailable());

        map.reserve("1A");
        assertFalse(seat.isAvailable());
        assertEquals(11, map.getAvailableCount());
        assertThrows(SeatNotAvailableException.class, () -> map.reserve("1A"));

        map.release("1a");
        assertTrue(seat.isAvailable());
        assertEquals(12, map.getAvailableCount());

        // Unknown seat throws SeatNotAvailableException
        assertThrows(SeatNotAvailableException.class, () -> map.getSeat("99Z"));
        assertThrows(SeatNotAvailableException.class, () -> map.reserve(" "));
        assertThrows(InvalidInputException.class, () -> new SeatMap("", new Aircraft("A320", 12, 4)));

        // Returned lists are defensive copies
        List<Seat> copy = map.getAvailableSeats();
        copy.clear();
        assertEquals(12, map.getAvailableCount());
    }
}
