package airline.storage;

import airline.ReservationSystem;
import airline.booking.Booking;
import airline.booking.BookingStatus;
import airline.booking.Seat;
import airline.exceptions.AirlineException;
import airline.exceptions.InvalidInputException;
import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.CharterFlight;
import airline.flights.DomesticFlight;
import airline.flights.Flight;
import airline.flights.InternationalFlight;
import airline.payment.CashPayment;
import airline.payment.Payment;
import airline.payment.WalletPayment;
import airline.users.Admin;
import airline.users.FrequentFlyer;
import airline.users.Passenger;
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

    /**
     * Adds extra live-status flights (IN AIR, LANDED), additional users across all tiers/roles,
     * and sample bookings (CONFIRMED scheduled, CONFIRMED in-air, CONFIRMED landed, and CANCELLED)
     * for interactive app exploration while keeping {@link #seed} minimal for contract tests.
     */
    public void seedDemoShowcase(ReservationSystem rs) {
        if (rs == null) {
            throw new InvalidInputException("ReservationSystem cannot be null.");
        }
        seedExtraFlights(rs);
        seedExtraUsers(rs);
        seedDemoBookings(rs);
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

    private void seedExtraFlights(ReservationSystem rs) {
        Airline egyptAir = new Airline("EgyptAir", "MS");
        Airline emirates = new Airline("Emirates", "EK");
        Airline qatar = new Airline("Qatar Airways", "QR");
        Airline britishAirways = new Airline("British Airways", "BA");
        Airline lufthansa = new Airline("Lufthansa", "LH");
        Airline iberia = new Airline("Iberia", "IB");
        Airline klm = new Airline("KLM Royal Dutch", "KL");
        Airline ana = new Airline("All Nippon Airways", "NH");
        Airline singapore = new Airline("Singapore Airlines", "SQ");
        Airline nileCharter = new Airline("Nile Executive Charter", "NX");

        Aircraft a320 = new Aircraft("Airbus A320", 180, 6);
        Aircraft b787 = new Aircraft("Boeing 787-9", 240, 9);
        Aircraft b777 = new Aircraft("Boeing 777-300ER", 300, 10);
        Aircraft g650 = new Aircraft("Gulfstream G650", 18, 2);

        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
        LocalDateTime base = now.plusDays(2).withMinute(0);

        List<Flight> extraFlights = List.of(
                // --- IN AIR (16 live planes spanning all continents on Radar) ---
                new InternationalFlight(
                        "FL-1007", "CAI", "DXB",
                        now.minusHours(2), now.plusHours(2),
                        410.0, b787, egyptAir, false, 70.0),
                new InternationalFlight(
                        "FL-1008", "LHR", "CDG",
                        now.minusMinutes(45), now.plusMinutes(50),
                        220.0, a320, britishAirways, false, 45.0),
                new InternationalFlight(
                        "FL-1009", "NRT", "LAX",
                        now.minusHours(4), now.plusHours(6),
                        920.0, b777, ana, true, 140.0),
                new CharterFlight(
                        "FL-1010", "CDG", "GRU",
                        now.minusHours(3), now.plusHours(5),
                        1200.0, g650, nileCharter, 3200.0, 6),
                new InternationalFlight(
                        "FL-1013", "JFK", "LHR",
                        now.minusHours(3), now.plusHours(4),
                        740.0, b777, britishAirways, true, 115.0),
                new InternationalFlight(
                        "FL-1014", "YYZ", "FRA",
                        now.minusHours(5), now.plusHours(3),
                        680.0, b787, lufthansa, true, 105.0),
                new InternationalFlight(
                        "FL-1015", "MAD", "GRU",
                        now.minusHours(6), now.plusHours(4),
                        810.0, b787, iberia, false, 110.0),
                new InternationalFlight(
                        "FL-1016", "DOH", "SIN",
                        now.minusHours(3), now.plusHours(5),
                        620.0, b777, qatar, false, 90.0),
                new InternationalFlight(
                        "FL-1017", "DEL", "NRT",
                        now.minusHours(4), now.plusHours(3),
                        590.0, b787, ana, true, 85.0),
                new InternationalFlight(
                        "FL-1018", "CAI", "JNB",
                        now.minusHours(4), now.plusHours(4),
                        560.0, b787, egyptAir, false, 80.0),
                new InternationalFlight(
                        "FL-1019", "DXB", "SYD",
                        now.minusHours(7), now.plusHours(6),
                        1050.0, b777, emirates, true, 145.0),
                new DomesticFlight(
                        "FL-1020", "LAX", "JFK",
                        now.minusHours(2), now.plusHours(3),
                        310.0, a320, britishAirways),
                new InternationalFlight(
                        "FL-1021", "AMS", "IST",
                        now.minusMinutes(75), now.plusMinutes(115),
                        295.0, a320, klm, false, 55.0),
                new CharterFlight(
                        "FL-1022", "FCO", "NBO",
                        now.minusHours(3), now.plusHours(4),
                        1150.0, g650, nileCharter, 2900.0, 4),
                new DomesticFlight(
                        "FL-1023", "JED", "RUH",
                        now.minusMinutes(35), now.plusMinutes(55),
                        155.0, a320, qatar),
                new InternationalFlight(
                        "FL-1024", "SIN", "NRT",
                        now.minusHours(2), now.plusHours(5),
                        670.0, b787, singapore, true, 92.0),

                // --- LANDED ---
                new DomesticFlight(
                        "FL-1011", "RUH", "JED",
                        now.minusHours(4), now.minusHours(2),
                        145.0, a320, emirates),
                new InternationalFlight(
                        "FL-1012", "SIN", "SYD",
                        now.minusHours(10), now.minusHours(2),
                        640.0, b787, emirates, true, 88.0),

                // --- ADDITIONAL SCHEDULED (bookable upcoming flights) ---
                new InternationalFlight(
                        "FL-1025", "CAI", "FCO",
                        base.plusDays(1).withHour(13), base.plusDays(1).withHour(16).withMinute(30),
                        340.0, a320, egyptAir, true, 65.0),
                new InternationalFlight(
                        "FL-1026", "DOH", "LHR",
                        base.plusDays(2).withHour(8), base.plusDays(2).withHour(15),
                        690.0, b777, qatar, true, 110.0),
                new InternationalFlight(
                        "FL-1027", "FRA", "JFK",
                        base.plusDays(3).withHour(11), base.plusDays(3).withHour(19),
                        760.0, b787, lufthansa, true, 120.0),
                new InternationalFlight(
                        "FL-1028", "DXB", "NRT",
                        base.plusDays(4).withHour(3), base.plusDays(4).withHour(13),
                        890.0, b777, emirates, true, 130.0));

        for (Flight flight : extraFlights) {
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
                        "Eiad Salama",
                        "eiad@airline.com",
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

    private void seedExtraUsers(ReservationSystem rs) {
        List<Person> extraUsers = List.of(
                new RegularPassenger(
                        "PS-2004",
                        "Nadia Mansour",
                        "nadia@airline.com",
                        "+201044445555",
                        Person.hashPassword("pass1234"),
                        "EG409112",
                        "Egyptian",
                        420.0),
                new FrequentFlyer(
                        "PS-2005",
                        "Karim Tarek",
                        "karim@airline.com",
                        "+971501234567",
                        Person.hashPassword("pass1234"),
                        "AE774210",
                        "Emirati",
                        1850.0,
                        28500),
                new VIPPassenger(
                        "PS-2006",
                        "Layla Nabil",
                        "layla@airline.com",
                        "+447700900123",
                        Person.hashPassword("pass1234"),
                        "UK552091",
                        "British",
                        4500.0,
                        45),
                new RegularPassenger(
                        "PS-2007",
                        "Youssef Adel",
                        "youssef@airline.com",
                        "+201066667777",
                        Person.hashPassword("pass1234"),
                        "EG612045",
                        "Egyptian",
                        120.0),
                new Admin(
                        "AD-3002",
                        "Mona Farouk",
                        "ops@airline.com",
                        "+201000000002",
                        Person.hashPassword("admin123")));

        for (Person user : extraUsers) {
            rs.getUserManager().register(user);
            IdGenerator.observe(user.getId());
        }
    }

    private void seedDemoBookings(ReservationSystem rs) {
        try {
            Passenger sara = rs.getUserManager().findById("PS-2001");
            Passenger omar = rs.getUserManager().findById("PS-2002");
            Passenger eiad = rs.getUserManager().findById("PS-2003");
            Passenger layla = rs.getUserManager().findById("PS-2006");

            // 1. Confirmed scheduled bookings (modifiable: change seat & cancel allowed)
            runDemoStep("Eiad FL-1001", () -> rs.bookAndPay(eiad, "FL-1001", "2A", new CashPayment(eiad)));
            // Economy seat 12A fits comfortably inside Omar's $600 wallet balance
            runDemoStep("Omar FL-1002", () -> rs.bookAndPay(omar, "FL-1002", "12A", new WalletPayment(omar)));
            runDemoStep("Layla FL-1006", () -> rs.bookAndPay(layla, "FL-1006", "1A", new CashPayment(layla)));

            // 2. Cancelled booking (shows CANCELLED badge)
            runDemoStep("Sara FL-1003 cancelled", () -> {
                Booking cancelled = rs.holdSeat(sara, "FL-1003", "12A");
                rs.cancelBooking(cancelled.getBookingId());
            });

            // 3. Confirmed IN AIR booking (shows IN AIR badge & locked cancel/change seat)
            runDemoStep("Eiad FL-1007 in-air", () -> restoreDemoConfirmedBooking(rs, eiad, "FL-1007", "4A"));

            // 4. Confirmed LANDED booking (shows LANDED / ARRIVED lock)
            runDemoStep("Eiad FL-1012 landed", () -> restoreDemoConfirmedBooking(rs, eiad, "FL-1012", "6C"));
        } catch (AirlineException | RuntimeException e) {
            System.err.println("Demo booking seeding failed: " + e.getMessage());
        }
    }

    @FunctionalInterface
    private interface DemoBookingAction {
        void run() throws AirlineException;
    }

    private static void runDemoStep(String label, DemoBookingAction action) {
        try {
            action.run();
        } catch (AirlineException | RuntimeException e) {
            System.err.println("Demo booking '" + label + "' failed: " + e.getMessage());
        }
    }

    private void restoreDemoConfirmedBooking(
            ReservationSystem rs, Passenger passenger, String flightId, String seatNumber) throws AirlineException {
        Flight flight = rs.getFlightManager().findById(flightId);
        Seat seat = rs.getBookingManager().getSeatMap(flightId).getSeat(seatNumber);
        String bookingId = IdGenerator.next("BK", 4001);
        LocalDateTime createdAt = flight.getDepartureTime().minusDays(1);
        Booking draft = new Booking(bookingId, passenger, flight, seat, BookingStatus.PENDING, createdAt);
        Payment completed = rs.getPaymentManager().pay(draft, new CashPayment(passenger));
        Booking confirmed = new Booking(
                bookingId, passenger, flight, seat, BookingStatus.CONFIRMED, createdAt, completed.getPaymentId());
        rs.getBookingManager().restoreBooking(confirmed);
        passenger.addBookingId(bookingId);
    }
}
