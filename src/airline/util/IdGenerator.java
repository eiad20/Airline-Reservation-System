package airline.util;

import java.util.HashMap;
import java.util.Map;

/**
 * Shared ID generation (owned by M5, used by everyone).
 *
 * IDs look like "FL-1001": a prefix, a dash, and a number.
 *  - next("FL", 1001) -> "FL-1001", then "FL-1002", ...
 *  - observe("FL-1050") makes sure the next FL id is at least "FL-1051".
 *
 * The prefix may be passed with or without the trailing dash ("FL" or "FL-").
 */
public final class IdGenerator {

    /** Highest number handed out or observed, per prefix (without dash). */
    private static final Map<String, Integer> highest = new HashMap<>();

    private IdGenerator() { }

    public static synchronized String next(String prefix, int start) {
        String p = cleanPrefix(prefix);
        int last = highest.getOrDefault(p, start - 1);
        int n = Math.max(last, start - 1) + 1;
        highest.put(p, n);
        return p + "-" + n;
    }

    /** Record an existing id (from seed data or loaded from storage). */
    public static synchronized void observe(String id) {
        if (id == null) return;
        int dash = id.lastIndexOf('-');
        if (dash <= 0 || dash == id.length() - 1) return;
        String p = id.substring(0, dash);
        int n;
        try {
            n = Integer.parseInt(id.substring(dash + 1));
        } catch (NumberFormatException e) {
            return; // not one of our ids, ignore
        }
        highest.merge(p, n, Math::max);
    }

    /** For tests only: forget everything. */
    static synchronized void reset() {
        highest.clear();
    }

    private static String cleanPrefix(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            throw new IllegalArgumentException("prefix must not be empty");
        }
        return prefix.endsWith("-") ? prefix.substring(0, prefix.length() - 1) : prefix;
    }
}
