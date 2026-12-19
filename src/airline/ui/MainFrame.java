package airline.ui;

import airline.ReservationSystem;
import airline.booking.Booking;
import airline.exceptions.AirlineException;
import airline.payment.Invoice;
import airline.preview.PassportCover;
import airline.preview.PassportOverlay;
import airline.preview.RadarView;
import airline.preview.TicketView;
import airline.users.Admin;
import airline.users.Passenger;
import airline.users.Person;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

// Main window: top bar, one visible screen at a time, plus the passport and ticket overlays.
public class MainFrame extends StackPane {

    private static final String NAV_IDLE = "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #CBD5E1; "
            + "-fx-background-color: transparent; -fx-background-radius: 7; -fx-padding: 6 12 6 12;";
    private static final String NAV_ACTIVE = "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0B1626; "
            + "-fx-background-color: #D4AF37; -fx-background-radius: 7; -fx-padding: 6 12 6 12;";

    private final ReservationSystem rs;
    private final StackPane content = new StackPane();
    private final HBox navBar = new HBox(10);
    private final Label userStatus = new Label("Guest");
    private final Map<Screen, Label> navButtons = new LinkedHashMap<>();
    private final Map<Screen, Node> screens = new LinkedHashMap<>();

    private final RadarView radar;
    private final LoginPanel login;
    private final FlightsPanel flights;
    private final MyBookingsPanel bookings;
    private final AdminPanel admin;
    private final StackPane paymentHost = new StackPane();
    private final TicketView ticketView = new TicketView();
    private final BookingServiceAdapter bookingService;

    private PassportCover cover;
    private PassportOverlay overlay;
    private Person user;
    private Booking checkout;          // booking currently in the payment screen
    private boolean checkoutPaid;

    public MainFrame(ReservationSystem rs) {
        this.rs = rs;
        this.bookingService = new BookingServiceAdapter(rs);

        radar = new RadarView(rs.getFlightManager());
        login = new LoginPanel(rs.getUserManager(), this::onLogin);
        flights = new FlightsPanel(rs, this::startCheckout);
        bookings = new MyBookingsPanel(bookingService);
        admin = new AdminPanel(rs);

        bookings.setOnViewTicket(t -> ticketView.show(t.getTicketId(), t.getBookingId(), t.getPassengerName(),
                t.getFlightId(), t.getRoute(), t.getDepartureText(), t.getSeatNumber(), t.getSeatClass(), t.getPrice()));
        bookings.setOnTrackFlight(id -> { Navigator.goTo(Screen.RADAR); radar.focusFlight(id); });
        bookings.setOnWalletChanged(this::refreshWallet);

        screens.put(Screen.LOGIN, login);
        screens.put(Screen.RADAR, radar);
        screens.put(Screen.FLIGHTS, flights);
        screens.put(Screen.BOOKINGS, bookings);
        screens.put(Screen.PAYMENT, paymentHost);
        screens.put(Screen.ADMIN, admin);
        content.getChildren().addAll(screens.values());

        BorderPane shell = new BorderPane();
        shell.setTop(buildTopBar());
        shell.setCenter(content);
        shell.setStyle("-fx-background-color: #0B1626;");
        getChildren().addAll(shell, ticketView);

        Navigator.install(this::show);
        setUser(null);
        Navigator.goTo(Screen.LOGIN);
    }

    // Call when the window closes.
    public void shutdown() {
        radar.stopAnimation();
        admin.stopAnimation();
    }

    // login and session

    private void onLogin(Person p) {
        setUser(p);
        Navigator.goTo(p instanceof Admin ? Screen.ADMIN : Screen.RADAR);
    }

    private void signOut() {
        abandonCheckout();
        setUser(null);
        Navigator.goTo(Screen.LOGIN);
    }

    private void setUser(Person p) {
        this.user = p;
        Passenger passenger = p instanceof Passenger ps ? ps : null;
        userStatus.setText(p == null ? "Guest" : "Signed in: " + p.getName() + " (" + p.getRole() + ")");
        bookings.setPassenger(passenger);
        flights.setPassenger(passenger);
        rebuildPassport(passenger);
        rebuildNav();
    }

    // checkout

    private void startCheckout(airline.flights.Flight flight, airline.booking.Seat seat) {
        if (!(user instanceof Passenger passenger)) return;
        abandonCheckout();
        Booking[] held = new Booking[1];
        boolean ok = UiErrors.run(() ->
                held[0] = rs.holdSeat(passenger, flight.getFlightId(), seat.getSeatNumber()));
        if (!ok) { flights.refresh(); return; }
        checkout = held[0];
        checkoutPaid = false;

        bookings.refresh();
        var panel = new PaymentPanel(rs.getPaymentManager(), checkout);
        panel.setOnWalletChanged(this::refreshWallet);
        panel.setOnPaymentSuccess(this::onPaid);
        panel.setOnBack(() -> {
            if (checkoutPaid) { Navigator.goTo(Screen.BOOKINGS); }
            else { abandonCheckout(); Navigator.goTo(Screen.FLIGHTS); }
        });
        paymentHost.getChildren().setAll(panel);
        Navigator.goTo(Screen.PAYMENT);
    }

    private void onPaid(Invoice invoice) {
        Booking b = checkout;
        if (b == null) return;
        if (!UiErrors.run(() -> rs.confirmPaid(b, invoice.getPayment()))) {
            checkout = null;
            Navigator.goTo(Screen.FLIGHTS);
            return;
        }
        checkoutPaid = true;
        UiErrors.run(() -> {
            var t = bookingService.getTicket(b.getBookingId());
            ticketView.show(t.getTicketId(), t.getBookingId(), t.getPassengerName(), t.getFlightId(),
                    t.getRoute(), t.getDepartureText(), t.getSeatNumber(), t.getSeatClass(), t.getPrice());
        });
        rebuildPassport(user instanceof Passenger ps ? ps : null);   // adds the new stamp
        refreshWallet();
    }

    private void abandonCheckout() {
        if (checkout != null && !checkoutPaid) rs.abandonCheckout(checkout);
        checkout = null;
        checkoutPaid = false;
    }

    private void refreshWallet() {
        if (overlay != null) overlay.refreshWalletBalance();
        bookings.refresh();
    }

    // screens

    private void show(Screen target) {
        if (target != Screen.PAYMENT && checkout != null && !checkoutPaid) abandonCheckout();
        boolean allowed = switch (target) {
            case LOGIN -> true;
            case ADMIN -> user instanceof Admin;
            default -> user != null && !(user instanceof Admin && target != Screen.RADAR);
        };
        Screen shown = allowed ? target : Screen.LOGIN;
        screens.forEach((s, node) -> { node.setVisible(s == shown); node.setManaged(s == shown); });

        switch (shown) {
            case BOOKINGS -> bookings.refresh();
            case FLIGHTS -> flights.refresh();
            case RADAR -> radar.refreshFlights();
            case ADMIN -> admin.refresh();
            default -> { }
        }
        boolean passportOk = shown == Screen.RADAR && user instanceof Passenger;
        if (overlay != null && !passportOk && overlay.isOpen()) overlay.close();
        if (cover != null) {
            boolean v = passportOk && !overlay.isOpen();
            cover.setVisible(v);
            cover.setManaged(v);
        }
        navButtons.forEach((s, b) -> b.setStyle(s == shown ? NAV_ACTIVE : NAV_IDLE));
    }

    private HBox buildTopBar() {
        Label brand = new Label("\u2708 AIRLINE RESERVATION");
        brand.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        userStatus.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #CBD5E1; -fx-padding: 0 92 0 0;");
        HBox bar = new HBox(10, brand, navBar, spacer, userStatus);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10, 16, 10, 16));
        bar.setStyle("-fx-background-color: #091526; -fx-border-color: #1E324B; -fx-border-width: 0 0 1 0;");
        return bar;
    }

    // Nav buttons depend on who is signed in.
    private void rebuildNav() {
        navBar.getChildren().clear();
        navButtons.clear();
        if (user == null) {
            addNav("Sign In / Register", Screen.LOGIN);
        } else if (user instanceof Admin) {
            addNav("Dashboard", Screen.ADMIN);
            addNav("Live Radar", Screen.RADAR);
            addSignOut();
        } else {
            addNav("Live Radar", Screen.RADAR);
            addNav("Flights", Screen.FLIGHTS);
            addNav("My Bookings", Screen.BOOKINGS);
            addSignOut();
        }
    }

    private void addNav(String text, Screen screen) {
        Label b = new Label(text);
        b.setCursor(Cursor.HAND);
        b.setStyle(NAV_IDLE);
        b.setOnMouseClicked(e -> Navigator.goTo(screen));
        navButtons.put(screen, b);
        navBar.getChildren().add(b);
    }

    private void addSignOut() {
        Label b = new Label("Sign out");
        b.setCursor(Cursor.HAND);
        b.setStyle(NAV_IDLE);
        b.setOnMouseClicked(e -> signOut());
        navBar.getChildren().add(b);
    }

    // passport

    private void rebuildPassport(Passenger passenger) {
        if (cover != null) getChildren().remove(cover);
        if (overlay != null) getChildren().remove(overlay);
        getChildren().remove(ticketView);
        cover = null;
        overlay = null;
        if (passenger != null) {
            cover = new PassportCover(passenger);
            overlay = new PassportOverlay(passenger, new BookingStampSource(rs));
            overlay.setCoverNode(cover);
            overlay.setOnWalletChanged(bookings::refresh);
            cover.setOnCoverClick(overlay::open);
            StackPane.setAlignment(cover, Pos.TOP_RIGHT);
            StackPane.setMargin(cover, new Insets(56, 18, 0, 0));
            getChildren().addAll(cover, overlay);
        }
        getChildren().add(ticketView);
        ticketView.toFront();
        boolean visible = cover != null && Navigator.current() == Screen.RADAR;
        if (cover != null) { cover.setVisible(visible); cover.setManaged(visible); }
    }
}
