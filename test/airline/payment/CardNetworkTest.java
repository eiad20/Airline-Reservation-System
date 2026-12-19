package airline.payment;

import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CardNetworkTest {

    @Test
    void detect_identifiesVisaMastercardAmexDiscoverAndUnknown() {
        assertEquals(CardNetwork.VISA, CardNetwork.detect("4242-4242-4242-4242"));
        assertEquals(CardNetwork.VISA, CardNetwork.detect("4"));

        // mastercard covers 51-55 and 2221-2720
        assertEquals(CardNetwork.MASTERCARD, CardNetwork.detect("5555 5555 5555 4444"));
        assertEquals(CardNetwork.MASTERCARD, CardNetwork.detect("5100123412341234"));
        assertEquals(CardNetwork.MASTERCARD, CardNetwork.detect("2221000000000009"));
        assertEquals(CardNetwork.MASTERCARD, CardNetwork.detect("2720999999999999"));
        assertEquals(CardNetwork.UNKNOWN, CardNetwork.detect("2220999999999999"));
        assertEquals(CardNetwork.UNKNOWN, CardNetwork.detect("5012345678901234"));

        assertEquals(CardNetwork.AMEX, CardNetwork.detect("378282246310005"));
        assertEquals(CardNetwork.AMEX, CardNetwork.detect("340000000000009"));

        assertEquals(CardNetwork.DISCOVER, CardNetwork.detect("6011111111111117"));
        assertEquals(CardNetwork.DISCOVER, CardNetwork.detect("6500000000000000"));
        assertEquals(CardNetwork.DISCOVER, CardNetwork.detect("6440000000000000"));

        assertEquals(CardNetwork.UNKNOWN, CardNetwork.detect(null));
        assertEquals(CardNetwork.UNKNOWN, CardNetwork.detect(""));
        assertEquals(CardNetwork.UNKNOWN, CardNetwork.detect("9999111122223333"));
    }

    @Test
    void creditCardPayment_exposesDetectedNetwork() {
        Passenger payer = new RegularPassenger(
                "PS-2600", "Nadia", "nadia@airline.com", "+201012345678",
                Person.hashPassword("secret123"), "EG112233", "Egyptian", 0.0);

        CreditCardPayment visa = new CreditCardPayment(payer, "4242-4242-4242-4242", "12/29");
        CreditCardPayment mc = new CreditCardPayment(payer, "5555 5555 5555 4444", "12/29");

        assertEquals(CardNetwork.VISA, visa.getCardNetwork());
        assertEquals(CardNetwork.MASTERCARD, mc.getCardNetwork());
        assertTrue(visa.toString().contains("Visa"));
        assertTrue(mc.toString().contains("Mastercard"));
    }
}
