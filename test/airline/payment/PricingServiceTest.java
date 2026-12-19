package airline.payment;

import airline.booking.BusinessSeat;
import airline.booking.EconomySeat;
import airline.booking.FirstClassSeat;
import airline.exceptions.InvalidInputException;
import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.CharterFlight;
import airline.flights.DomesticFlight;
import airline.flights.Flight;
import airline.flights.InternationalFlight;
import airline.users.FrequentFlyer;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import airline.users.VIPPassenger;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PricingServiceTest {

    private static final Aircraft AIRCRAFT = new Aircraft("Airbus A320", 180, 6);
    private static final Airline AIRLINE = new Airline("EgyptAir", "MS");
    private static final LocalDateTime DEP = LocalDateTime.of(2027, 3, 10, 9, 0);
    private static final LocalDateTime ARR = LocalDateTime.of(2027, 3, 10, 12, 30);

    private static Passenger regular() {
        return new RegularPassenger(
                "PS-2001", "Ali Regular", "ali@airline.com", "+201000000001",
                Person.hashPassword("pass123"), "EG111111", "Egyptian", 500.0);
    }

    private static Passenger frequent() {
        return new FrequentFlyer(
                "PS-2002", "Nour Frequent", "nour@airline.com", "+201000000002",
                Person.hashPassword("pass123"), "EG222222", "Egyptian", 500.0, 12000);
    }

    private static Passenger vip() {
        return new VIPPassenger(
                "PS-2003", "Hana VIP", "hana@airline.com", "+201000000003",
                Person.hashPassword("pass123"), "EG333333", "Egyptian", 500.0, 30);
    }

    @Test
    void round2_roundsToTwoDecimalsAndRejectsNonFinite() {
        assertEquals(12.35, PricingService.round2(12.345), 0.0001);
        assertEquals(12.34, PricingService.round2(12.344), 0.0001);
        assertEquals(0.0, PricingService.round2(-0.0001), 0.0001);
        assertThrows(InvalidInputException.class, () -> PricingService.round2(Double.NaN));
        assertThrows(InvalidInputException.class, () -> PricingService.round2(Double.POSITIVE_INFINITY));
    }

    @Test
    void calculateFinalPrice_domesticEconomyRegular_appliesNoDiscountAndServiceFee() {
        PricingService pricing = new PricingService();
        Flight flight = new DomesticFlight("FL-1001", "CAI", "SSH", DEP, ARR, 200.0, AIRCRAFT, AIRLINE);

        double total = pricing.calculateFinalPrice(flight, new EconomySeat("12A"), regular());

        // 200 * 1.0 * (1 - 0.0) + 25 = 225.00
        assertEquals(225.00, total, 0.0001);
        assertEquals(0.0, pricing.getDiscountRate(regular()), 0.0001);
        assertEquals(200.00, pricing.calculateSeatAdjustedFare(flight, new EconomySeat("12A")), 0.0001);
        assertEquals(0.00, pricing.calculateDiscountAmount(flight, new EconomySeat("12A"), regular()), 0.0001);
    }

    @Test
    void calculateFinalPrice_internationalBusinessFrequentFlyer_appliesTaxesMultiplierAndTenPercentDiscount() {
        PricingService pricing = new PricingService();
        Flight flight = new InternationalFlight(
                "FL-1002", "CAI", "LHR", DEP, ARR, 500.0, AIRCRAFT, AIRLINE, true, 100.0);

        double total = pricing.calculateFinalPrice(flight, new BusinessSeat("5B"), frequent());

        // (500 + 100) * 2.0 * (1 - 0.10) + 25 = 1080 + 25 = 1105.00
        assertEquals(1105.00, total, 0.0001);
        assertEquals(1200.00, pricing.calculateSeatAdjustedFare(flight, new BusinessSeat("5B")), 0.0001);
        assertEquals(120.00, pricing.calculateDiscountAmount(flight, new BusinessSeat("5B"), frequent()), 0.0001);
    }

    @Test
    void calculateFinalPrice_charterFirstClassVip_appliesFixedPriceMultiplierAndTwentyPercentDiscount() {
        PricingService pricing = new PricingService();
        Flight flight = new CharterFlight(
                "FL-1003", "CAI", "DXB", DEP, ARR, 800.0, AIRCRAFT, AIRLINE, 1000.0, 5);

        double total = pricing.calculateFinalPrice(flight, new FirstClassSeat("1A"), vip());

        // 1000 * 3.5 * (1 - 0.20) + 25 = 2800 + 25 = 2825.00
        assertEquals(2825.00, total, 0.0001);
        assertEquals(3500.00, pricing.calculateSeatAdjustedFare(flight, new FirstClassSeat("1A")), 0.0001);
        assertEquals(700.00, pricing.calculateDiscountAmount(flight, new FirstClassSeat("1A"), vip()), 0.0001);
    }

    @Test
    void calculateFinalPrice_fractionalResult_roundsToTwoDecimals() {
        PricingService pricing = new PricingService();
        Flight flight = new DomesticFlight("FL-1004", "CAI", "HRG", DEP, ARR, 133.33, AIRCRAFT, AIRLINE);

        // 133.33 * 3.5 * 0.90 + 25 = 419.9895 + 25 = 444.9895 -> 444.99
        double total = pricing.calculateFinalPrice(flight, new FirstClassSeat("2A"), frequent());
        assertEquals(444.99, total, 0.0001);
    }

    @Test
    void customServiceFeeAndNullValidation_workCorrectly() {
        PricingService zeroFee = new PricingService(0.0);
        Flight flight = new DomesticFlight("FL-1005", "CAI", "ASW", DEP, ARR, 150.0, AIRCRAFT, AIRLINE);
        assertEquals(150.00, zeroFee.calculateFinalPrice(flight, new EconomySeat("15C"), regular()), 0.0001);

        assertThrows(InvalidInputException.class, () -> new PricingService(-5.0));
        assertThrows(InvalidInputException.class, () -> new PricingService(Double.NaN));

        PricingService pricing = new PricingService();
        assertThrows(InvalidInputException.class, () -> pricing.calculateFinalPrice(null, new EconomySeat("10A"), regular()));
        assertThrows(InvalidInputException.class, () -> pricing.calculateFinalPrice(flight, null, regular()));
        assertThrows(InvalidInputException.class, () -> pricing.calculateFinalPrice(flight, new EconomySeat("10A"), null));
    }
}
