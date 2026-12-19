package airline.booking;

import airline.exceptions.InvalidInputException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeatHierarchyTest {

    @Test
    void concreteSeats_haveExpectedClassesMultipliersAndServices() {
        Seat econ = new EconomySeat("12a");
        Seat biz = new BusinessSeat("4B", false);
        Seat first = new FirstClassSeat("1C");

        assertEquals("12A", econ.getSeatNumber());
        assertEquals("ECONOMY", econ.getSeatClass());
        assertEquals(1.0, econ.getPriceMultiplier(), 0.0001);
        assertTrue(econ.isAvailable());
        assertFalse(econ.getExtraServices().isEmpty());

        assertEquals("4B", biz.getSeatNumber());
        assertEquals("BUSINESS", biz.getSeatClass());
        assertEquals(2.0, biz.getPriceMultiplier(), 0.0001);
        assertFalse(biz.isAvailable());
        assertFalse(biz.getExtraServices().isEmpty());

        assertEquals("1C", first.getSeatNumber());
        assertEquals("FIRST", first.getSeatClass());
        assertEquals(3.5, first.getPriceMultiplier(), 0.0001);
        assertTrue(first.isAvailable());
        assertFalse(first.getExtraServices().isEmpty());
    }

    @Test
    void seat_equalityIsBySeatNumberAndRejectsBlank() {
        Seat s1 = new EconomySeat("10A");
        Seat s2 = new BusinessSeat("10a", false);
        Seat s3 = new EconomySeat("10B");

        assertEquals(s1, s2);
        assertEquals(s1.hashCode(), s2.hashCode());
        assertNotEquals(s1, s3);

        assertThrows(InvalidInputException.class, () -> new EconomySeat("  "));
        assertThrows(InvalidInputException.class, () -> new FirstClassSeat(null));
    }

    @Test
    void seat_packagePrivateSetterUpdatesAvailability() {
        Seat seat = new EconomySeat("5A");
        assertTrue(seat.isAvailable());
        seat.setAvailable(false);
        assertFalse(seat.isAvailable());
        assertTrue(seat.toString().contains("OCCUPIED"));
        seat.setAvailable(true);
        assertTrue(seat.isAvailable());
        assertTrue(seat.toString().contains("AVAILABLE"));
    }
}
