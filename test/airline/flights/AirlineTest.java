package airline.flights;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import airline.exceptions.InvalidInputException;
import org.junit.jupiter.api.Test;

class AirlineTest {

    @Test
    void constructorTrimsFieldsAndFormatsToString() {
        Airline airline = new Airline("  EgyptAir  ", "  MS  ");

        assertEquals("EgyptAir", airline.getName());
        assertEquals("MS", airline.getCode());
        assertEquals("EgyptAir (MS)", airline.toString());
    }

    @Test
    void settersUpdateValidValuesAndRejectBlankOrNull() {
        Airline airline = new Airline("EgyptAir", "MS");

        airline.setName("  Lufthansa ");
        airline.setCode(" LH ");

        assertEquals("Lufthansa", airline.getName());
        assertEquals("LH", airline.getCode());

        assertThrows(InvalidInputException.class, () -> airline.setName(null));
        assertThrows(InvalidInputException.class, () -> airline.setName("   "));
        assertThrows(InvalidInputException.class, () -> airline.setCode(null));
        assertThrows(InvalidInputException.class, () -> airline.setCode(""));
    }

    @Test
    void constructorRejectsInvalidNameOrCode() {
        assertThrows(InvalidInputException.class, () -> new Airline(null, "MS"));
        assertThrows(InvalidInputException.class, () -> new Airline(" ", "MS"));
        assertThrows(InvalidInputException.class, () -> new Airline("EgyptAir", null));
        assertThrows(InvalidInputException.class, () -> new Airline("EgyptAir", "  "));
    }

    @Test
    void equalsAndHashCodeCompareNameAndCode() {
        Airline a1 = new Airline("EgyptAir", "MS");
        Airline a2 = new Airline("EgyptAir", "MS");
        Airline differentCode = new Airline("EgyptAir", "EG");

        assertEquals(a1, a2);
        assertEquals(a1.hashCode(), a2.hashCode());
        assertNotEquals(a1, differentCode);
        assertNotEquals(a1, null);
    }
}
