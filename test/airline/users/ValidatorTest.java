package airline.users;

import airline.exceptions.InvalidInputException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ValidatorTest {

    @Test
    void validateNonBlank_acceptsNonBlankAndRejectsNullOrBlank() {
        assertDoesNotThrow(() -> Validator.validateNonBlank("Ziad", "Name"));
        assertThrows(InvalidInputException.class, () -> Validator.validateNonBlank(null, "Name"));
        assertThrows(InvalidInputException.class, () -> Validator.validateNonBlank("   ", "Name"));
    }

    @Test
    void validateEmail_acceptsValidEmail() {
        assertDoesNotThrow(() -> Validator.validateEmail("alice@example.com"));
    }

    @Test
    void validateEmail_rejectsInvalidEmail() {
        assertThrows(InvalidInputException.class, () -> Validator.validateEmail("not-an-email"));
        assertThrows(InvalidInputException.class, () -> Validator.validateEmail(" "));
    }

    @Test
    void validatePassport_acceptsValidPassport() {
        assertDoesNotThrow(() -> Validator.validatePassport("AB123456"));
    }

    @Test
    void validatePassport_rejectsInvalidPassport() {
        assertThrows(InvalidInputException.class, () -> Validator.validatePassport("123"));
        assertThrows(InvalidInputException.class, () -> Validator.validatePassport("AB-12345"));
    }

    @Test
    void validatePhone_acceptsValidPhone() {
        assertDoesNotThrow(() -> Validator.validatePhone("+201012345678"));
    }

    @Test
    void validatePhone_rejectsInvalidPhone() {
        assertThrows(InvalidInputException.class, () -> Validator.validatePhone("12345"));
    }

    @Test
    void validatePassword_rejectsShortPassword() {
        assertDoesNotThrow(() -> Validator.validatePassword("secret1"));
        assertThrows(InvalidInputException.class, () -> Validator.validatePassword("12345"));
    }

    @Test
    void validateCard_acceptsValidLuhnAndFutureExpiry() {
        assertDoesNotThrow(() -> Validator.validateCard("4532 0151 1283 0366", "12/30"));
    }

    @Test
    void validateCard_rejectsInvalidOrExpiredCard() {
        assertThrows(InvalidInputException.class, () -> Validator.validateCard("4532 0151 1283 0367", "12/30"));
        assertThrows(InvalidInputException.class, () -> Validator.validateCard("4532 0151 1283 0366", "01/20"));
        assertThrows(InvalidInputException.class, () -> Validator.validateCard("4532 0151 1283 0366", "2030-12"));
    }
}
