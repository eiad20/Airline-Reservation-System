package airline.users;

import airline.exceptions.InsufficientFundsException;
import airline.exceptions.InvalidInputException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FrequentFlyerTest {

    private FrequentFlyer flyer;

    @BeforeEach
    void setUp() {
        String hashedPass = Person.hashPassword("secret123");
        flyer = new FrequentFlyer(
                "PS-2001",
                "Ali Hassan",
                "ali@example.com",
                "+201001234567",
                hashedPass,
                "A1234567",
                "Egyptian",
                100.0,
                500
        );
    }

    @Test
    void constructorAndGetters_setInitialValuesCorrectly() {
        assertEquals("PS-2001", flyer.getId());
        assertEquals("Ali Hassan", flyer.getName());
        assertEquals("FREQUENT", flyer.getRole());
        assertEquals(0.10, flyer.getDiscountRate(), 0.0001);
        assertEquals(100.0, flyer.getWalletBalance(), 0.001);
        assertEquals(500, flyer.getMiles());
    }

    @Test
    void deposit_validAmount_increasesBalance() {
        flyer.deposit(50.25);
        assertEquals(150.25, flyer.getWalletBalance(), 0.001);
    }

    @Test
    void deposit_zeroOrNegative_throwsInvalidInputException() {
        assertThrows(InvalidInputException.class, () -> flyer.deposit(0));
        assertThrows(InvalidInputException.class, () -> flyer.deposit(-20.0));
    }

    @Test
    void withdraw_exactBalance_succeedsAndLeavesZero() throws InsufficientFundsException {
        flyer.withdraw(100.0);
        assertEquals(0.0, flyer.getWalletBalance(), 0.001);
    }

    @Test
    void withdraw_moreThanBalance_throwsInsufficientFundsException() {
        InsufficientFundsException ex = assertThrows(
                InsufficientFundsException.class,
                () -> flyer.withdraw(150.0)
        );
        assertEquals(100.0, ex.getBalance(), 0.001);
        assertEquals(150.0, ex.getAmount(), 0.001);
    }

    @Test
    void getBookingIds_returnsDefensiveCopy() {
        flyer.addBookingId("BK-4001");
        flyer.addBookingId("BK-4001"); // duplicate should be ignored

        List<String> copy = flyer.getBookingIds();
        assertEquals(1, copy.size());

        copy.clear(); // mutating the returned list must not affect the internal list
        assertEquals(1, flyer.getBookingIds().size());
    }

    @Test
    void addMiles_validAndInvalidInputs() {
        flyer.addMiles(250);
        assertEquals(750, flyer.getMiles());

        assertThrows(InvalidInputException.class, () -> flyer.addMiles(0));
        assertThrows(InvalidInputException.class, () -> flyer.addMiles(-10));
    }

    @Test
    void equalsAndHashCode_dependOnlyOnId() {
        FrequentFlyer sameIdDifferentName = new FrequentFlyer(
                "PS-2001", "Other Name", "other@example.com", "01000000000", "hash", "B999999", "Egyptian"
        );
        FrequentFlyer differentId = new FrequentFlyer(
                "PS-2002", "Ali Hassan", "ali@example.com", "+201001234567", "hash", "A1234567", "Egyptian"
        );

        assertEquals(flyer, sameIdDifferentName);
        assertEquals(flyer.hashCode(), sameIdDifferentName.hashCode());
        assertNotEquals(flyer, differentId);
    }
}