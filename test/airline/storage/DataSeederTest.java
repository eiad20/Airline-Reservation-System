package airline.storage;

import airline.ReservationSystem;
import airline.exceptions.InvalidInputException;
import airline.flights.CharterFlight;
import airline.flights.DomesticFlight;
import airline.flights.Flight;
import airline.flights.InternationalFlight;
import airline.users.Admin;
import airline.users.FrequentFlyer;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import airline.users.VIPPassenger;
import airline.util.IdGenerator;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DataSeederTest {

    @Test
    void seed_populatesAllFlightTypesUserTiersAdminAndWallets() throws Exception {
        ReservationSystem rs = new ReservationSystem();
        new DataSeeder().seed(rs);

        List<Flight> flights = rs.getFlightManager().getAllFlights();
        assertEquals(6, flights.size());
        assertTrue(flights.stream().anyMatch(f -> f instanceof DomesticFlight));
        assertTrue(flights.stream().anyMatch(f -> f instanceof InternationalFlight));
        assertTrue(flights.stream().anyMatch(f -> f instanceof CharterFlight));

        assertEquals(4, rs.getUserManager().getAllUsers().size());
        assertEquals(3, rs.getUserManager().getAllPassengers().size());

        Passenger sara = rs.getUserManager().findById("PS-2001");
        Passenger omar = rs.getUserManager().findById("PS-2002");
        Passenger ziad = rs.getUserManager().findById("PS-2003");
        assertInstanceOf(RegularPassenger.class, sara);
        assertInstanceOf(FrequentFlyer.class, omar);
        assertInstanceOf(VIPPassenger.class, ziad);
        assertEquals(250.0, sara.getWalletBalance(), 0.0001);
        assertEquals(1250.50, ziad.getWalletBalance(), 0.0001);

        Person ziadLogin = rs.getUserManager().login("ziad@airline.com", "pass1234");
        assertEquals("PS-2003", ziadLogin.getId());

        Person adminLogin = rs.getUserManager().login("admin@airline.com", "admin123");
        assertInstanceOf(Admin.class, adminLogin);
        assertEquals("AD-3001", adminLogin.getId());
    }

    @Test
    void seed_observesAllSeededIdsSoNextGeneratedIdsDoNotCollide() {
        ReservationSystem rs = new ReservationSystem();
        new DataSeeder().seed(rs);

        String nextFlight = IdGenerator.next("FL", 1001);
        String nextPassenger = IdGenerator.next("PS", 2001);
        String nextAdmin = IdGenerator.next("AD", 3001);

        int flNum = Integer.parseInt(nextFlight.substring(3));
        int psNum = Integer.parseInt(nextPassenger.substring(3));
        int adNum = Integer.parseInt(nextAdmin.substring(3));

        assertTrue(flNum > 1006);
        assertTrue(psNum > 2003);
        assertTrue(adNum > 3001);
    }

    @Test
    void seed_rejectsNullReservationSystem() {
        assertThrows(InvalidInputException.class, () -> new DataSeeder().seed(null));
    }
}
