package airline.users;

import airline.exceptions.InsufficientFundsException;
import airline.exceptions.InvalidInputException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PassengerTest {

    private Passenger passenger;

    @BeforeEach
    void setUp() {
        passenger = new RegularPassenger(
                "PS-1001",
                "Omar Khaled",
                "omar@example.com",
                "+201012345678",
                Person.hashPassword("pass123"),
                "EG123456",
                "Egyptian",
                100.556
        );
    }

    @Test
    void constructors_initializeFieldsAndRoundInitialBalance() {
        assertEquals("EG123456", passenger.getPassport());
        assertEquals("Egyptian", passenger.getNationality());
        assertEquals(100.56, passenger.getWalletBalance(), 0.0001);
        assertTrue(passenger.getBookingIds().isEmpty());

        Passenger zeroBalancePassenger = new RegularPassenger(
                "PS-1002", "Nour", "nour@example.com", "+201012345679", "hash", "EG654321", "Egyptian"
        );
        assertEquals(0.0, zeroBalancePassenger.getWalletBalance(), 0.0001);
    }

    @Test
    void deposit_roundsAndAccumulatesCorrectly() {
        Passenger p = new RegularPassenger(
                "PS-1003", "Test", "test@example.com", "+201000000001", "hash", "EG111222", "Egyptian", 0.0
        );
        p.deposit(0.1);
        p.deposit(0.2);
        assertEquals(0.30, p.getWalletBalance(), 0.0001);
    }

    @Test
    void deposit_nonPositiveAmount_throwsInvalidInputException() {
        assertThrows(InvalidInputException.class, () -> passenger.deposit(0.0));
        assertThrows(InvalidInputException.class, () -> passenger.deposit(-5.0));
    }

    @Test
    void withdraw_handlesFloatingPointExactBalance() throws InsufficientFundsException {
        Passenger p = new RegularPassenger(
                "PS-1004", "Test", "test@example.com", "+201000000002", "hash", "EG333444", "Egyptian", 0.0
        );
        p.deposit(0.1);
        p.deposit(0.2);

        assertDoesNotThrow(() -> p.withdraw(0.3));
        assertEquals(0.0, p.getWalletBalance(), 0.0001);
    }

    @Test
    void withdraw_nonPositiveOrInsufficientFunds_throwsExpectedExceptions() {
        assertThrows(InvalidInputException.class, () -> passenger.withdraw(0.0));
        assertThrows(InvalidInputException.class, () -> passenger.withdraw(-10.0));

        InsufficientFundsException ex = assertThrows(
                InsufficientFundsException.class,
                () -> passenger.withdraw(200.0)
        );
        assertEquals(100.56, ex.getBalance(), 0.0001);
        assertEquals(200.0, ex.getAmount(), 0.0001);
    }

    @Test
    void bookingIds_ignoreNullAndDuplicatesAndReturnDefensiveCopy() {
        passenger.addBookingId(null);
        passenger.addBookingId("BK-101");
        passenger.addBookingId("BK-101");
        passenger.addBookingId("BK-102");

        List<String> ids = passenger.getBookingIds();
        assertEquals(List.of("BK-101", "BK-102"), ids);

        ids.clear();
        assertEquals(2, passenger.getBookingIds().size());
    }
}
