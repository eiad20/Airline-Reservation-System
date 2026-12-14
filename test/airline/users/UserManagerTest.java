package airline.users;

import airline.exceptions.InvalidInputException;
import airline.exceptions.InvalidPassengerException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UserManagerTest {

    private UserManager userManager;
    private RegularPassenger passenger;
    private Admin admin;

    @BeforeEach
    void setUp() {
        userManager = new UserManager();
        passenger = new RegularPassenger(
                "PS-1001",
                "Ali Hassan",
                "ali@example.com",
                "+201001234567",
                Person.hashPassword("secret123"),
                "AB123456",
                "Egyptian",
                200.0
        );
        admin = new Admin(
                "AD-1001",
                "Sara Admin",
                "sara@airline.com",
                "+201112223334",
                Person.hashPassword("adminPass")
        );
    }

    @Test
    void register_validPassengerAndAdmin_storesBothCorrectly() {
        userManager.register(passenger);
        userManager.register(admin);

        assertEquals(2, userManager.getAllUsers().size());
        assertEquals(1, userManager.getAllPassengers().size());
        assertEquals(passenger, userManager.getAllPassengers().get(0));
    }

    @Test
    void register_nullOrDuplicateIdOrDuplicateEmail_throwsInvalidInputException() {
        assertThrows(InvalidInputException.class, () -> userManager.register(null));

        userManager.register(passenger);

        RegularPassenger sameIdLowercase = new RegularPassenger(
                "  ps-1001  ",
                "Other User",
                "other@example.com",
                "+201099999999",
                Person.hashPassword("pass123"),
                "CD654321",
                "Egyptian"
        );
        assertThrows(InvalidInputException.class, () -> userManager.register(sameIdLowercase));

        RegularPassenger sameEmailUppercase = new RegularPassenger(
                "PS-1002",
                "Other User",
                "  ALI@EXAMPLE.COM  ",
                "+201099999999",
                Person.hashPassword("pass123"),
                "CD654321",
                "Egyptian"
        );
        assertThrows(InvalidInputException.class, () -> userManager.register(sameEmailUppercase));
    }

    @Test
    void register_invalidUserFields_throwsInvalidInputException() {
        RegularPassenger badEmail = new RegularPassenger(
                "PS-2001", "Ali", "bad-email", "+201001234567", "hash", "AB123456", "Egyptian"
        );
        RegularPassenger badPassport = new RegularPassenger(
                "PS-2002", "Ali", "ali2@example.com", "+201001234567", "hash", "12", "Egyptian"
        );
        RegularPassenger blankNationality = new RegularPassenger(
                "PS-2003", "Ali", "ali3@example.com", "+201001234567", "hash", "AB123456", "   "
        );

        assertThrows(InvalidInputException.class, () -> userManager.register(badEmail));
        assertThrows(InvalidInputException.class, () -> userManager.register(badPassport));
        assertThrows(InvalidInputException.class, () -> userManager.register(blankNationality));
    }

    @Test
    void login_validCredentials_returnsMatchingUserCaseInsensitively() {
        userManager.register(passenger);
        userManager.register(admin);

        Person loggedInPassenger = userManager.login("  ALI@example.com ", "secret123");
        Person loggedInAdmin = userManager.login("sara@airline.com", "adminPass");

        assertEquals(passenger, loggedInPassenger);
        assertEquals(admin, loggedInAdmin);
    }

    @Test
    void login_wrongPasswordUnknownEmailOrBlankInputs_throwsInvalidInputException() {
        userManager.register(passenger);

        assertThrows(InvalidInputException.class, () -> userManager.login("ali@example.com", "wrongPass"));
        assertThrows(InvalidInputException.class, () -> userManager.login("unknown@example.com", "secret123"));
        assertThrows(InvalidInputException.class, () -> userManager.login(" ", "secret123"));
        assertThrows(InvalidInputException.class, () -> userManager.login("ali@example.com", ""));
    }

    @Test
    void findById_handlesCaseInsensitiveLookupAndRejectsInvalidOrAdminIds() throws InvalidPassengerException {
        userManager.register(passenger);
        userManager.register(admin);

        assertEquals(passenger, userManager.findById("  ps-1001 "));

        InvalidPassengerException missingEx = assertThrows(
                InvalidPassengerException.class,
                () -> userManager.findById("PS-9999")
        );
        assertEquals("PS-9999", missingEx.getPassengerId());

        InvalidPassengerException adminEx = assertThrows(
                InvalidPassengerException.class,
                () -> userManager.findById("AD-1001")
        );
        assertEquals("AD-1001", adminEx.getPassengerId());

        assertThrows(InvalidInputException.class, () -> userManager.findById(null));
        assertThrows(InvalidInputException.class, () -> userManager.findById("   "));
    }

    @Test
    void removeUser_removesExistingAndThrowsForMissingOrBlank() throws InvalidPassengerException {
        userManager.register(passenger);

        userManager.removeUser("ps-1001");
        assertTrue(userManager.getAllUsers().isEmpty());

        InvalidPassengerException missingEx = assertThrows(
                InvalidPassengerException.class,
                () -> userManager.removeUser("PS-1001")
        );
        assertEquals("PS-1001", missingEx.getPassengerId());

        assertThrows(InvalidInputException.class, () -> userManager.removeUser("  "));
        assertThrows(InvalidInputException.class, () -> userManager.removeUser(null));
    }

    @Test
    void restoreUser_restoresDirectlyAndRejectsNull() throws InvalidPassengerException {
        assertThrows(InvalidInputException.class, () -> userManager.restoreUser(null));

        userManager.restoreUser(passenger);
        assertEquals(passenger, userManager.findById("PS-1001"));
    }

    @Test
    void getAllUsersAndGetAllPassengers_returnDefensiveCopies() {
        userManager.register(passenger);
        userManager.register(admin);

        List<Person> usersCopy = userManager.getAllUsers();
        List<Passenger> passengersCopy = userManager.getAllPassengers();

        usersCopy.clear();
        passengersCopy.clear();

        assertEquals(2, userManager.getAllUsers().size());
        assertEquals(1, userManager.getAllPassengers().size());
    }
}
