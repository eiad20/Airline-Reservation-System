package airline.preview;

import airline.exceptions.AirlineException;
import airline.exceptions.BookingNotFoundException;
import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.CharterFlight;
import airline.flights.DomesticFlight;
import airline.flights.FlightManager;
import airline.flights.InternationalFlight;
import airline.ui.LoginPanel;
import airline.ui.MyBookingsPanel;
import airline.users.Admin;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.UserManager;
import airline.users.VIPPassenger;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * Standalone JavaFX preview harness for testing RadarView, PassportOverlay, LoginPanel, and MyBookingsPanel.
 */
public class PreviewApp extends Application {

    private static final double WINDOW_WIDTH = 1280.0;
    private static final double WINDOW_HEIGHT = 820.0;
    private static final double COVER_MARGIN = 18.0;

    private static final String NAV_BTN_IDLE =
            "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #CBD5E1; "
                    + "-fx-background-color: transparent; -fx-background-radius: 7; -fx-padding: 6 12 6 12;";
    private static final String NAV_BTN_ACTIVE =
            "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0B1626; "
                    + "-fx-background-color: #D4AF37; -fx-background-radius: 7; -fx-padding: 6 12 6 12;";

    private RadarView radarView;
    private MyBookingsPanel bookingsPanel;
    private LoginPanel loginPanel;
    private final TicketView ticketView = new TicketView();
    private final StackPane contentHost = new StackPane();
    private final StackPane rootOverlayHost = new StackPane();
    private final Label userStatusLabel = new Label();
    private final Map<String, Label> navButtons = new LinkedHashMap<>();

    private PassportCover activeCover;
    private PassportOverlay activeOverlay;
    private String currentScreen = "RADAR";

    /**
     * Launches the interactive preview window with stub flights, users, and bookings.
     */
    @Override
    public void start(Stage stage) {
        FlightManager flightManager = buildSampleFlights();
        UserManager userManager = new UserManager();
        Passenger defaultPassenger = buildSamplePassenger();
        userManager.register(defaultPassenger);
        userManager.register(new Admin(
                "AD-3001", "System Admin", "admin@airline.com", "+201000000001",
                Person.hashPassword("admin123")));

        radarView = new RadarView(flightManager);
        bookingsPanel = new MyBookingsPanel(new PreviewBookingService(flightManager));
        bookingsPanel.setOnViewTicket(ticket -> ticketView.show(
                ticket.getTicketId(),
                ticket.getBookingId(),
                ticket.getPassengerName(),
                ticket.getFlightId(),
                ticket.getRoute(),
                ticket.getDepartureText(),
                ticket.getSeatNumber(),
                ticket.getSeatClass(),
                ticket.getPrice()));
        bookingsPanel.setOnTrackFlight(flightId -> {
            showScreen("RADAR");
            radarView.focusFlight(flightId);
        });
        bookingsPanel.setOnWalletChanged(() -> {
            if (activeOverlay != null) {
                activeOverlay.refreshWalletBalance();
            }
        });
        loginPanel = new LoginPanel(userManager, user -> {
            setCurrentUser(user);
            showScreen("RADAR");
        });

        contentHost.getChildren().addAll(radarView, bookingsPanel, loginPanel);

        BorderPane shell = new BorderPane();
        shell.setTop(buildTopBar());
        shell.setCenter(contentHost);

        rootOverlayHost.getChildren().add(shell);

        setCurrentUser(defaultPassenger);
        showScreen("RADAR");

        Scene scene = new Scene(rootOverlayHost, WINDOW_WIDTH, WINDOW_HEIGHT);
        stage.setTitle("Preview - Radar, Passport & M2 UI");
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> stopRadar());
        stage.show();
    }

    /**
     * Ensures the radar animation timeline stops cleanly when the application exits.
     */
    @Override
    public void stop() {
        stopRadar();
    }

    /**
     * Entry point for running the standalone preview application.
     */
    public static void main(String[] args) {
        launch(args);
    }

    private HBox buildTopBar() {
        Label brand = new Label("✈ AIRLINE RESERVATION");
        brand.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");

        Label radarBtn = createNavButton("Live Radar", "RADAR");
        Label bookingsBtn = createNavButton("My Bookings", "BOOKINGS");
        Label loginBtn = createNavButton("Sign In / Register", "LOGIN");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        userStatusLabel.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #CBD5E1; -fx-padding: 0 92 0 0;");

        HBox bar = new HBox(10.0, brand, radarBtn, bookingsBtn, loginBtn, spacer, userStatusLabel);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10.0, 16.0, 10.0, 16.0));
        bar.setStyle("-fx-background-color: #091526; -fx-border-color: #1E324B; -fx-border-width: 0 0 1 0;");
        return bar;
    }

    private Label createNavButton(String text, String key) {
        Label btn = new Label(text);
        btn.setCursor(Cursor.HAND);
        btn.setOnMouseClicked(e -> showScreen(key));
        navButtons.put(key, btn);
        return btn;
    }

    private void showScreen(String key) {
        currentScreen = key;
        setVisibleNode(radarView, "RADAR".equals(key));
        setVisibleNode(bookingsPanel, "BOOKINGS".equals(key));
        setVisibleNode(loginPanel, "LOGIN".equals(key));

        if ("BOOKINGS".equals(key)) {
            bookingsPanel.refresh();
        }
        updatePassportVisibility();
        for (Map.Entry<String, Label> entry : navButtons.entrySet()) {
            entry.getValue().setStyle(entry.getKey().equals(key) ? NAV_BTN_ACTIVE : NAV_BTN_IDLE);
        }
    }

    private void updatePassportVisibility() {
        boolean showOnThisScreen = "RADAR".equals(currentScreen);
        if (activeOverlay != null && !showOnThisScreen && activeOverlay.isOpen()) {
            activeOverlay.close();
        }
        if (activeCover != null) {
            boolean coverVisible = showOnThisScreen && (activeOverlay == null || !activeOverlay.isOpen());
            activeCover.setVisible(coverVisible);
            activeCover.setManaged(coverVisible);
        }
    }

    private void setCurrentUser(Person user) {
        Passenger passenger = (user instanceof Passenger p) ? p : null;

        userStatusLabel.setText(user == null
                ? "Guest"
                : "Signed in: " + user.getName() + " (" + user.getRole() + ")");

        bookingsPanel.setPassenger(passenger);
        rebuildPassportFor(passenger);
    }

    private void rebuildPassportFor(Passenger passenger) {
        if (activeCover != null) {
            rootOverlayHost.getChildren().remove(activeCover);
        }
        if (activeOverlay != null) {
            rootOverlayHost.getChildren().remove(activeOverlay);
        }
        rootOverlayHost.getChildren().remove(ticketView);

        activeCover = new PassportCover(passenger);
        activeOverlay = new PassportOverlay(passenger, new StubStampSource());
        activeOverlay.setCoverNode(activeCover);
        activeOverlay.setOnWalletChanged(() -> bookingsPanel.refresh());
        activeCover.setOnCoverClick(activeOverlay::open);

        StackPane.setAlignment(activeCover, Pos.TOP_RIGHT);
        StackPane.setMargin(activeCover, new Insets(56.0, COVER_MARGIN, 0.0, 0.0));

        rootOverlayHost.getChildren().addAll(activeCover, activeOverlay, ticketView);
        ticketView.toFront();
        updatePassportVisibility();
    }

    private static void setVisibleNode(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private void stopRadar() {
        if (radarView != null) {
            radarView.stopAnimation();
        }
    }

    private static FlightManager buildSampleFlights() {
        FlightManager manager = new FlightManager();
        LocalDateTime now = LocalDateTime.now();

        Airline egyptAir = new Airline("EgyptAir", "MS");
        Airline emirates = new Airline("Emirates", "EK");
        Airline britishAirways = new Airline("British Airways", "BA");
        Airline ana = new Airline("All Nippon Airways", "NH");
        Airline privateJet = new Airline("Nile Executive Charter", "NX");

        Aircraft a320 = new Aircraft("Airbus A320", 150, 6);
        Aircraft b777 = new Aircraft("Boeing 777-300ER", 300, 10);
        Aircraft b787 = new Aircraft("Boeing 787-9", 240, 9);
        Aircraft g650 = new Aircraft("Gulfstream G650", 18, 2);

        manager.addFlight(new InternationalFlight(
                "FL-1001", "CAI", "LHR",
                now.minusHours(3), now.plusHours(1),
                480.0, b787, egyptAir, true, 95.0));

        manager.addFlight(new InternationalFlight(
                "FL-1002", "DXB", "IST",
                now.minusMinutes(90), now.plusHours(2),
                360.0, a320, emirates, false, 65.0));

        manager.addFlight(new InternationalFlight(
                "FL-1003", "NRT", "LAX",
                now.minusHours(4), now.plusHours(6),
                920.0, b777, ana, true, 140.0));

        manager.addFlight(new InternationalFlight(
                "FL-1004", "LHR", "JFK",
                now.minusHours(3), now.plusHours(4),
                710.0, b777, britishAirways, true, 115.0));

        manager.addFlight(new DomesticFlight(
                "FL-1005", "JFK", "LAX",
                now.minusHours(2), now.plusHours(3),
                290.0, a320, britishAirways));

        manager.addFlight(new CharterFlight(
                "FL-1006", "CDG", "GRU",
                now.minusHours(5), now.plusHours(6),
                1200.0, g650, privateJet, 4500.0, 6));

        manager.addFlight(new InternationalFlight(
                "FL-1007", "SIN", "SYD",
                now.minusHours(2), now.plusHours(5),
                640.0, b787, emirates, true, 88.0));

        manager.addFlight(new DomesticFlight(
                "FL-1008", "RUH", "JED",
                now.plusHours(3), now.plusHours(5),
                145.0, a320, emirates));

        manager.addFlight(new CharterFlight(
                "FL-1009", "MAD", "FCO",
                now.plusHours(2), now.plusHours(4),
                310.0, g650, privateJet, 1800.0, 4));

        manager.addFlight(new InternationalFlight(
                "FL-1010", "NBO", "JNB",
                now.minusHours(5), now.minusHours(1),
                410.0, a320, egyptAir, false, 52.0));

        return manager;
    }

    private static Passenger buildSamplePassenger() {
        VIPPassenger passenger = new VIPPassenger(
                "PS-2001",
                "Eiad Salama",
                "eiad@airline.com",
                "+201012345678",
                Person.hashPassword("previewPass"),
                "EG849201",
                "Egyptian",
                1250.50,
                30
        );
        passenger.addBookingId("BK-4001");
        passenger.addBookingId("BK-4002");
        passenger.addBookingId("BK-4003");
        passenger.addBookingId("BK-4004");
        passenger.addBookingId("BK-4005");
        passenger.addBookingId("BK-4006");
        return passenger;
    }

    /**
     * In-memory preview adapter for MyBookingsPanel until M3's BookingManager lands.
     */
    private static final class PreviewBookingService implements MyBookingsPanel.BookingService {
        private static final class Entry {
            final String bookingId;
            final String passengerId;
            final String passengerName;
            final String flightId;
            final String route;
            final String departure;
            String seatNumber;
            final String seatClass;
            String status;
            final double price;
            final List<String> availableSeats;

            Entry(String bookingId, String passengerId, String passengerName, String flightId,
                    String route, String departure, String seatNumber, String seatClass,
                    String status, double price, List<String> availableSeats) {
                this.bookingId = bookingId;
                this.passengerId = passengerId;
                this.passengerName = passengerName;
                this.flightId = flightId;
                this.route = route;
                this.departure = departure;
                this.seatNumber = seatNumber;
                this.seatClass = seatClass;
                this.status = status;
                this.price = price;
                this.availableSeats = new ArrayList<>(availableSeats);
            }
        }

        private final FlightManager flightManager;
        private final Map<String, Entry> entries = new LinkedHashMap<>();

        PreviewBookingService(FlightManager flightManager) {
            this.flightManager = flightManager;
            add(new Entry("BK-4001", "PS-2001", "Eiad Salama", "FL-1001",
                    "CAI → LHR", "Today, 14:30", "2A", "First", "CONFIRMED", 1635.0,
                    List.of("1A", "1D", "2C", "3A", "3D", "4B")));
            add(new Entry("BK-4002", "PS-2001", "Eiad Salama", "FL-1002",
                    "DXB → IST", "Tomorrow, 09:15", "5C", "Business", "CONFIRMED", 705.0,
                    List.of("4A", "4D", "5B", "6A", "6C", "7D")));
            add(new Entry("BK-4003", "PS-2001", "Eiad Salama", "FL-1008",
                    "RUH → JED", "In 3 hours", "14A", "Economy", "PENDING", 141.0,
                    List.of("12B", "13C", "14C", "14D", "15A", "15D")));
        }

        private void add(Entry e) {
            entries.put(e.bookingId, e);
        }

        private String lockReasonFor(Entry e, String action) {
            if (e == null || "CANCELLED".equalsIgnoreCase(e.status) || flightManager == null) {
                return null;
            }
            try {
                airline.flights.Flight f = flightManager.findById(e.flightId);
                LocalDateTime now = LocalDateTime.now();
                if (!now.isBefore(f.getArrivalTime())) {
                    return "Cannot " + action + " booking " + e.bookingId + ": the flight has already arrived.";
                }
                if (!now.isBefore(f.getDepartureTime())) {
                    return "Cannot " + action + " booking " + e.bookingId
                            + ": the flight has already departed (you cannot change seats or cancel once on board).";
                }
            } catch (AirlineException ignored) {
                // ignore unknown preview flight
            }
            return null;
        }

        @Override
        public List<MyBookingsPanel.BookingSummary> getBookingsFor(Passenger passenger) {
            List<MyBookingsPanel.BookingSummary> list = new ArrayList<>();
            if (passenger == null) {
                return list;
            }
            for (Entry e : entries.values()) {
                if (e.passengerId.equalsIgnoreCase(passenger.getId())) {
                    list.add(new MyBookingsPanel.BookingSummary(
                            e.bookingId, e.flightId, e.route, e.departure,
                            e.seatNumber, e.seatClass, e.status, e.price, e.availableSeats,
                            lockReasonFor(e, "modify")));
                }
            }
            return list;
        }

        @Override
        public void cancelBooking(String bookingId) throws AirlineException {
            Entry e = entries.get(bookingId);
            if (e == null) {
                throw new BookingNotFoundException(bookingId);
            }
            String lock = lockReasonFor(e, "cancel");
            if (lock != null) {
                throw new airline.exceptions.InvalidInputException(lock);
            }
            e.status = "CANCELLED";
        }

        @Override
        public void changeSeat(String bookingId, String newSeatNumber) throws AirlineException {
            Entry e = entries.get(bookingId);
            if (e == null) {
                throw new BookingNotFoundException(bookingId);
            }
            String lock = lockReasonFor(e, "change seat for");
            if (lock != null) {
                throw new airline.exceptions.InvalidInputException(lock);
            }
            if (e.seatNumber != null && !e.availableSeats.contains(e.seatNumber)) {
                e.availableSeats.add(e.seatNumber);
            }
            e.availableSeats.remove(newSeatNumber);
            e.seatNumber = newSeatNumber;
        }

        @Override
        public MyBookingsPanel.TicketSummary getTicket(String bookingId) throws AirlineException {
            Entry e = entries.get(bookingId);
            if (e == null || !"CONFIRMED".equalsIgnoreCase(e.status)) {
                throw new BookingNotFoundException(bookingId);
            }
            String ticketId = bookingId.replace("BK-4", "TK-6");
            return new MyBookingsPanel.TicketSummary(
                    ticketId, e.bookingId, e.passengerName, e.flightId,
                    e.route, e.departure, e.seatNumber, e.seatClass, e.price);
        }
    }
}
