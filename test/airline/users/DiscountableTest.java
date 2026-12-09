package airline.users;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DiscountableTest {

    @Test
    void discountableImplementations_returnExpectedRates() {
        Discountable frequent = new FrequentFlyer(
                "PS-5001", "Ali", "ali@example.com", "+201000000010", "hash", "F123456", "Egyptian"
        );
        Discountable vip = new VIPPassenger(
                "PS-5002", "Nadia", "nadia@example.com", "+201000000011", "hash", "V123456", "Egyptian"
        );
        Passenger regular = new RegularPassenger(
                "PS-5003", "Tarek", "tarek@example.com", "+201000000012", "hash", "R123456", "Egyptian"
        );

        assertEquals(0.10, frequent.getDiscountRate(), 0.0001);
        assertEquals(0.20, vip.getDiscountRate(), 0.0001);
        assertFalse(regular instanceof Discountable);
    }
}
