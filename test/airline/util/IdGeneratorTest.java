package airline.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class IdGeneratorTest {

    @BeforeEach
    void clean() { IdGenerator.reset(); }

    @Test
    void startsAtGivenNumberAndIncrements() {
        assertEquals("BK-4001", IdGenerator.next("BK", 4001));
        assertEquals("BK-4002", IdGenerator.next("BK", 4001));
    }

    @Test
    void prefixesAreIndependent() {
        assertEquals("FL-1001", IdGenerator.next("FL", 1001));
        assertEquals("PS-2001", IdGenerator.next("PS", 2001));
        assertEquals("FL-1002", IdGenerator.next("FL", 1001));
    }

    @Test
    void observeAvoidsCollisionAfterLoad() {
        IdGenerator.observe("BK-4010");
        IdGenerator.observe("BK-4003"); // lower id must not move the counter back
        assertEquals("BK-4011", IdGenerator.next("BK", 4001));
    }

    @Test
    void observeBeforeFirstNextWorksForSeedData() {
        IdGenerator.observe("FL-1005");
        assertEquals("FL-1006", IdGenerator.next("FL", 1001));
    }

    @Test
    void acceptsPrefixWithTrailingDash() {
        assertEquals("PM-5001", IdGenerator.next("PM-", 5001));
    }

    @Test
    void ignoresMalformedIds() {
        IdGenerator.observe(null);
        IdGenerator.observe("garbage");
        IdGenerator.observe("BK-abc");
        assertEquals("BK-4001", IdGenerator.next("BK", 4001));
    }
}
