package airline.storage;

import airline.exceptions.InvalidInputException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// helper for quoting and parsing csv rows so commas or quotes in names dont break saved files
public final class CsvUtil {

    private CsvUtil() {
    }

    // wraps the field in double quotes and doubles inner quotes whenever special csv characters appear
    public static String quote(String field) {
        if (field == null) {
            return "";
        }
        boolean needsQuotes = field.indexOf(',') >= 0
                || field.indexOf('"') >= 0
                || field.indexOf('\n') >= 0
                || field.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return field;
        }
        return "\"" + field.replace("\"", "\"\"") + "\"";
    }

    public static String writeLine(List<String> fields) {
        if (fields == null) {
            throw new InvalidInputException("CSV fields cannot be null.");
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(quote(fields.get(i)));
        }
        return sb.toString();
    }

    // overload so FileStorage can pass columns directly without wrapping in a list every time
    public static String writeLine(String... fields) {
        if (fields == null) {
            throw new InvalidInputException("CSV fields cannot be null.");
        }
        return writeLine(Arrays.asList(fields));
    }

    // parses a single csv row back into raw field strings handling quoted commas and escaped quotes
    public static List<String> parseLine(String line) {
        if (line == null) {
            throw new InvalidInputException("CSV line cannot be null.");
        }
        String cleaned = line.endsWith("\r") ? line.substring(0, line.length() - 1) : line;
        List<String> result = new ArrayList<>();
        if (cleaned.isEmpty()) {
            return result;
        }

        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        boolean justClosedQuote = false;

        for (int i = 0; i < cleaned.length(); i++) {
            char c = cleaned.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    // doubled quote inside a quoted value means a literal quote character
                    if (i + 1 < cleaned.length() && cleaned.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                        justClosedQuote = true;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == ',') {
                    result.add(current.toString());
                    current.setLength(0);
                    justClosedQuote = false;
                } else if (c == '"' && current.length() == 0 && !justClosedQuote) {
                    inQuotes = true;
                } else if (justClosedQuote) {
                    throw new InvalidInputException("Malformed CSV line: unexpected character after closing quote.");
                } else if (c == '"') {
                    throw new InvalidInputException("Malformed CSV line: unescaped quote inside field.");
                } else {
                    current.append(c);
                }
            }
        }

        if (inQuotes) {
            throw new InvalidInputException("Malformed CSV line: unclosed quote.");
        }
        result.add(current.toString());
        return result;
    }
}
