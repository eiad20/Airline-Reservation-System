package airline.payment;

// card brand detection based on standard bin/iin prefixes so CreditCardPayment, Invoice, and PaymentPanel share one source of truth
public enum CardNetwork {
    VISA("Visa"),
    MASTERCARD("Mastercard"),
    AMEX("American Express"),
    DISCOVER("Discover"),
    UNKNOWN("Sky Card");

    private final String displayName;

    CardNetwork(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    // strips spaces and dashes then checks standard card prefix ranges
    public static CardNetwork detect(String cardNumber) {
        if (cardNumber == null) {
            return UNKNOWN;
        }
        String digits = cardNumber.replaceAll("\\D", "");
        if (digits.isEmpty()) {
            return UNKNOWN;
        }
        if (digits.startsWith("4")) {
            return VISA;
        }
        if (isMastercardPrefix(digits)) {
            return MASTERCARD;
        }
        if (digits.startsWith("34") || digits.startsWith("37")) {
            return AMEX;
        }
        if (digits.startsWith("6011") || digits.startsWith("65") || isDiscover64xPrefix(digits)) {
            return DISCOVER;
        }
        return UNKNOWN;
    }

    private static boolean isMastercardPrefix(String digits) {
        if (digits.length() >= 2) {
            int firstTwo = Integer.parseInt(digits.substring(0, 2));
            if (firstTwo >= 51 && firstTwo <= 55) {
                return true;
            }
        }
        if (digits.length() >= 4) {
            int firstFour = Integer.parseInt(digits.substring(0, 4));
            if (firstFour >= 2221 && firstFour <= 2720) {
                return true;
            }
        }
        return false;
    }

    private static boolean isDiscover64xPrefix(String digits) {
        if (digits.length() < 3) {
            return false;
        }
        int firstThree = Integer.parseInt(digits.substring(0, 3));
        return firstThree >= 644 && firstThree <= 649;
    }
}
