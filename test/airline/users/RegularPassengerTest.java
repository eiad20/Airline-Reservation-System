package airline.users;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RegularPassengerTest {

    @Test
    void defaultBalanceConstructor_setsZeroWalletAndRegularRole() {
        RegularPassenger passenger = new RegularPassenger(
                "PS-3001",
                "Laila",
                "laila@example.com",
                "+201234567890",
                Person.hashPassword("pass123"),
                "P987654",
                "Egyptian"
        );

        assertEquals("PS-3001", passenger.getId());
        assertEquals("REGULAR", passenger.getRole());
        assertEquals(0.0, passenger.getWalletBalance(), 0.0001);
        assertFalse(passenger instanceof Discountable);
    }

    @Test
    void fullConstructor_setsInitialWalletBalance() {
        RegularPassenger passenger = new RegularPassenger(
                "PS-3002",
                "Youssef",
                "youssef@example.com",
                "+201234567891",
                Person.hashPassword("pass123"),
                "P112233",
                "Egyptian",
                250.50
        );

        assertEquals("REGULAR", passenger.getRole());
        assertEquals(250.50, passenger.getWalletBalance(), 0.0001);
    }
}
