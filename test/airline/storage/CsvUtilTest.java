package airline.storage;

import airline.exceptions.InvalidInputException;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CsvUtilTest {

    @Test
    void quote_escapesCommasQuotesAndNewlinesOnlyWhenNeeded() {
        assertEquals("", CsvUtil.quote(null));
        assertEquals("plain", CsvUtil.quote("plain"));
        assertEquals("\"Ali, Sara\"", CsvUtil.quote("Ali, Sara"));
        assertEquals("\"Ali, \"\"Sara\"\" Hassan\"", CsvUtil.quote("Ali, \"Sara\" Hassan"));
        assertEquals("\"line1\nline2\"", CsvUtil.quote("line1\nline2"));
    }

    @Test
    void writeLineAndParseLine_roundTripSpecialCharactersAndEmptyFields() {
        List<String> original = Arrays.asList(
                "PS-2001",
                "Ali, \"Sara\" Hassan",
                "",
                "EG123456",
                "\"quoted\"",
                "");

        String row = CsvUtil.writeLine(original);
        List<String> parsed = CsvUtil.parseLine(row);

        assertEquals(original, parsed);
    }

    @Test
    void writeLineVarargsAndParseLine_handleSimpleRowsAndCrlf() {
        String row = CsvUtil.writeLine("FL-1001", "CAI", "LHR", "480.0");
        assertEquals("FL-1001,CAI,LHR,480.0", row);
        assertEquals(List.of("FL-1001", "CAI", "LHR", "480.0"), CsvUtil.parseLine(row + "\r"));
        assertTrue(CsvUtil.parseLine("").isEmpty());
    }

    @Test
    void invalidInputsAndMalformedQuotes_throwInvalidInputException() {
        assertThrows(InvalidInputException.class, () -> CsvUtil.writeLine((List<String>) null));
        assertThrows(InvalidInputException.class, () -> CsvUtil.writeLine((String[]) null));
        assertThrows(InvalidInputException.class, () -> CsvUtil.parseLine(null));
        assertThrows(InvalidInputException.class, () -> CsvUtil.parseLine("\"unclosed,field"));
        assertThrows(InvalidInputException.class, () -> CsvUtil.parseLine("\"abc\"def,next"));
        assertThrows(InvalidInputException.class, () -> CsvUtil.parseLine("ab\"c,next"));
    }
}
