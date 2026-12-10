package airline.users;

import airline.exceptions.InvalidInputException;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class Validator {
    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    private static final String PASSPORT_REGEX = "^[A-Z0-9]{6,9}$";
    private static final String PHONE_REGEX = "^\\+?\\d{10,15}$";
    private static final DateTimeFormatter EXPIRY_FORMAT = DateTimeFormatter.ofPattern("MM/yy");

    private Validator() {}

    public static void validateNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new InvalidInputException(fieldName + " is required.");
        }
    }

    public static void validateEmail(String email) {
        validateNonBlank(email, "Email");
        if (!email.trim().matches(EMAIL_REGEX)) {
            throw new InvalidInputException("Invalid email format.");
        }
    }

    public static void validatePassport(String passport) {
        validateNonBlank(passport, "Passport number");
        if (!passport.trim().toUpperCase().matches(PASSPORT_REGEX)) {
            throw new InvalidInputException("Passport must be 6 to 9 alphanumeric characters.");
        }
    }

    public static void validatePhone(String phone) {
        validateNonBlank(phone, "Phone number");
        String cleaned = phone.replaceAll("[\\s-]", "");
        if (!cleaned.matches(PHONE_REGEX)) {
            throw new InvalidInputException("Invalid phone number format.");
        }
    }

    public static void validatePassword(String rawPassword) {
        validateNonBlank(rawPassword, "Password");
        if (rawPassword.length() < 6) {
            throw new InvalidInputException("Password must be at least 6 characters.");
        }
    }

    public static void validateCard(String number, String expiry) {
        validateNonBlank(number, "Card number");
        String digits = number.replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{13,19}") || !passesLuhn(digits)) {
            throw new InvalidInputException("Invalid card number.");
        }

        validateNonBlank(expiry, "Card expiry date");
        try {
            YearMonth expDate = YearMonth.parse(expiry.trim(), EXPIRY_FORMAT);
            if (expDate.isBefore(YearMonth.now())) {
                throw new InvalidInputException("Card is expired.");
            }
        } catch (DateTimeParseException e) {
            throw new InvalidInputException("Expiry date must be in MM/YY format.");
        }
    }

    private static boolean passesLuhn(String digits) {
        int sum = 0;
        boolean doubleDigit = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doubleDigit) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            doubleDigit = !doubleDigit;
        }
        return sum % 10 == 0;
    }
}