package airline.users;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VIPPassengerTest {

    @Test
    void shortConstructor_setsDefaultZeroBalanceAnd20KgExtraBaggage() {
        VIPPassenger vip = new VIPPassenger(
                "PS-4001",
                "Hana",
                "hana@example.com",
                "+201112223333",
                Person.hashPassword("vipPass"),
                "V123456",
                "Egyptian"
        );

        assertEquals("VIP", vip.getRole());
        assertEquals(0.20, vip.getDiscountRate(), 0.0001);
        assertEquals(0.0, vip.getWalletBalance(), 0.0001);
        assertEquals(20, vip.getExtraBaggage());
    }

    @Test
    void fullConstructorAndBaggageSetter_workCorrectly() {
        VIPPassenger vip = new VIPPassenger(
                "PS-4002",
                "Karim",
                "karim@example.com",
                "+201112223334",
                Person.hashPassword("vipPass"),
                "V654321",
                "Egyptian",
                500.0,
                35
        );

        assertEquals(500.0, vip.getWalletBalance(), 0.0001);
        assertEquals(35, vip.getExtraBaggage());

        vip.setExtraBaggage(40);
        assertEquals(40, vip.getExtraBaggage());
    }
}
