package airline.flights;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import airline.exceptions.InvalidInputException;
import org.junit.jupiter.api.Test;

class AircraftTest {

    @Test
    void constructorTrimsModelAndFormatsToString() {
        Aircraft aircraft = new Aircraft("  Airbus A320  ", 180, 6);

        assertEquals("Airbus A320", aircraft.getModel());
        assertEquals(180, aircraft.getSeatCapacity());
        assertEquals(6, aircraft.getSeatsPerRow());
        assertEquals("Airbus A320 [180 seats, 6/row]", aircraft.toString());
    }

    @Test
    void settersUpdateValidValuesAndRejectInvalidInputs() {
        Aircraft aircraft = new Aircraft("Airbus A320", 180, 6);

        aircraft.setModel(" Boeing 787 ");
        aircraft.setSeatCapacity(250);
        aircraft.setSeatsPerRow(9);

        assertEquals("Boeing 787", aircraft.getModel());
        assertEquals(250, aircraft.getSeatCapacity());
        assertEquals(9, aircraft.getSeatsPerRow());

        assertThrows(InvalidInputException.class, () -> aircraft.setModel(null));
        assertThrows(InvalidInputException.class, () -> aircraft.setModel("   "));
        assertThrows(InvalidInputException.class, () -> aircraft.setSeatCapacity(0));
        assertThrows(InvalidInputException.class, () -> aircraft.setSeatCapacity(-10));
        assertThrows(InvalidInputException.class, () -> aircraft.setSeatsPerRow(0));
        assertThrows(InvalidInputException.class, () -> aircraft.setSeatsPerRow(-2));
    }

    @Test
    void constructorRejectsInvalidArguments() {
        assertThrows(InvalidInputException.class, () -> new Aircraft(null, 180, 6));
        assertThrows(InvalidInputException.class, () -> new Aircraft(" ", 180, 6));
        assertThrows(InvalidInputException.class, () -> new Aircraft("A320", 0, 6));
        assertThrows(InvalidInputException.class, () -> new Aircraft("A320", 180, 0));
    }

    @Test
    void equalsAndHashCodeCompareAllFields() {
        Aircraft a1 = new Aircraft("Airbus A320", 180, 6);
        Aircraft a2 = new Aircraft("Airbus A320", 180, 6);
        Aircraft differentCapacity = new Aircraft("Airbus A320", 150, 6);

        assertEquals(a1, a2);
        assertEquals(a1.hashCode(), a2.hashCode());
        assertNotEquals(a1, differentCapacity);
        assertNotEquals(a1, null);
    }
}
