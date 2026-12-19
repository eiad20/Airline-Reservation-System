package airline.storage;

import airline.ReservationSystem;
import airline.exceptions.InvalidInputException;
import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.CharterFlight;
import airline.flights.DomesticFlight;
import airline.flights.Flight;
import airline.flights.InternationalFlight;
import airline.users.Admin;
import airline.users.FrequentFlyer;
import airline.users.Person;
import airline.users.RegularPassenger;
import airline.users.VIPPassenger;
import airline.util.IdGenerator;
import java.time.LocalDateTime;
import java.util.List;

// populates a fresh ReservationSystem with sample airlines, flights, passengers, and an admin
public class DataSeeder {

    public void seed(ReservationSystem rs) {
        if (rs == null) {
            throw new InvalidInputException("ReservationSystem cannot be null.");
        }
        seedFlights(rs);
        seedUsers(rs);
    }

    private void seedFlights(ReservationSystem rs) {
        Airline egyptAir = new Airline("EgyptAir", "MS");
        Airline emirates = new Airline("Emirates", "EK");
        Airline britishAirways = new Airline("British Airways", "BA");
        Airline nileCharter = new Airline("Nile Executive Charter", "NX");

        Aircraft a320 = new Aircraft("Airbus A320", 180, 6);
        Aircraft b787 = new Aircraft("Boeing 787-9", 240, 9);
        Aircraft b777 = new Aircraft("Boeing 777-300ER", 300, 10);
        Aircraft g650 = new Aircraft("Gulfstream G650", 18, 2);

        LocalDateTime base = LocalDateTime.now().plusDays(2).withMinute(0).withSecond(0).withNano(0);

        // covers all three concrete flight types using fixed ids observed by IdGenerator
        List<Flight> sampleFlights = List.of(
                new InternationalFlight(
                        "FL-1001", "CAI", "LHR",
                        base.withHour(9), base.withHour(14),
                        480.0, b787, egyptAir, true, 95.0),
                new InternationalFlight(
                        "FL-1002", "DXB", "IST",
                        base.plusDays(1).withHour(11), base.plusDays(1).withHour(15),
                        360.0, a320, emirates, false, 65.0),
                new DomesticFlight(
                        "FL-1003", "CAI", "SSH",
                        base.plusDays(1).withHour(8), base.plusDays(1).withHour(9).withMinute(30),
                        180.0, a320, egyptAir),
                new InternationalFlight(
                        "FL-1004", "LHR", "JFK",
                        base.plusDays(2).withHour(10), base.plusDays(2).withHour(17),
                        710.0, b777, britishAirways, true, 115.0),
                new DomesticFlight(
                        "FL-1005", "JFK", "LAX",
                        base.plusDays(3).withHour(7), base.plusDays(3).withHour(13),
                        290.0, a320, britishAirways),
                new CharterFlight(
                        "FL-1006", "CDG", "DXB",
                        base.plusDays(4).withHour(14), base.plusDays(4).withHour(21),
                        1200.0, g650, nileCharter, 2400.0, 6));

        for (Flight flight : sampleFlights) {
            rs.getFlightManager().addFlight(flight);
            IdGenerator.observe(flight.getFlightId());
        }
    }

    private void seedUsers(ReservationSystem rs) {
        // one passenger of each tier with hashed passwords plus one admin account
        List<Person> sampleUsers = List.of(
                new RegularPassenger(
                        "PS-2001",
                        "Sara Hassan",
                        "sara@airline.com",
                        "+201011112222",
                        Person.hashPassword("pass1234"),
                        "EG102938",
                        "Egyptian",
                        250.0),
                new FrequentFlyer(
                        "PS-2002",
                        "Omar Khaled",
                        "omar@airline.com",
                        "+201022223333",
                        Person.hashPassword("pass1234"),
                        "EG203948",
                        "Egyptian",
                        600.0,
                        12000),
                new VIPPassenger(
                        "PS-2003",
                        "Ziad Salama",
                        "ziad@airline.com",
                        "+201033334444",
                        Person.hashPassword("pass1234"),
                        "EG849201",
                        "Egyptian",
                        1250.50,
                        30),
                new Admin(
                        "AD-3001",
                        "System Admin",
                        "admin@airline.com",
                        "+201000000001",
                        Person.hashPassword("admin123")));

        for (Person user : sampleUsers) {
            rs.getUserManager().register(user);
            IdGenerator.observe(user.getId());
        }
    }
}
