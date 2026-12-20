package airline.ui;

import airline.ReservationSystem;
import airline.booking.Booking;
import airline.flights.Flight;
import airline.payment.Invoice;
import airline.preview.PassportCover;
import airline.preview.PassportOverlay;
import airline.preview.RadarView;
import airline.storage.FileStorage;
import airline.users.Admin;
import airline.users.Passenger;
import airline.users.Person;
import airline.util.IdGenerator;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

// main window shell wiring all 5 modules together plus csv auto save on every change
public class MainFrame extends StackPane {

    private static final String NAV_IDLE = "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #CBD5E1; "
            + "-fx-background-color: transparent; -fx-background-radius: 7; -fx-padding: 6 12 6 12;";
    private static final String NAV_ACTIVE = "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0B1626; "
            + "-fx-background-color: #D4AF37; -fx-background-radius: 7; -fx-padding: 6 12 6 12;";

    private final ReservationSystem rs;
    private final FileStorage storage;
    private final BorderPane shell = new BorderPane();
    private final StackPane content = new StackPane();
    private final HBox navBar = new HBox(10);
    private final Label brandLabel = new Label("\u2708 AIRLINE RESERVATION");
    private final Label userStatus = new Label("Guest");
    private final ComboBox<Theme> themePicker = new ComboBox<>(FXCollections.observableArrayList(Theme.values()));
    private final HBox windowControls = new HBox(4);
    private final Label minWinBtn = new Label("\u2014");
    private final Label maxWinBtn = new Label("\u25A1");
    private final Label closeWinBtn = new Label("\u2715");
    private Stage hostStage;
    private HBox topBar;
    private Theme currentTheme = Theme.NAVY_GOLD;
    private final Map<Screen, Label> navButtons = new LinkedHashMap<>();
    private final Map<Screen, Node> screens = new LinkedHashMap<>();

    private final RadarView radar;
    private final LoginPanel login;
    private final FlightsPanel flights;
    private final BookingPanel bookingPanel;
    private final MyBookingsPanel bookings;
    private final AdminPanel admin;
    private final StackPane paymentHost = new StackPane();
    private final TicketView ticketView = new TicketView();
    private final BookingServiceAdapter bookingService;

    private PassportCover cover;
    private PassportOverlay overlay;
    private Person user;
    private Booking checkout;
    private boolean checkoutPaid;
    private String pendingTicketBookingId;

    public MainFrame(ReservationSystem rs) {
        this(rs, new FileStorage());
    }

    public MainFrame(ReservationSystem rs, FileStorage storage) {
        this.rs = rs;
        this.storage = storage == null ? new FileStorage() : storage;
        this.bookingService = new BookingServiceAdapter(rs, this::onBookingMutated);

        radar = new RadarView(rs.getFlightManager());
        // passes IdGenerator supplier so newly registered passengers get real non colliding PS ids
        login = new LoginPanel(rs.getUserManager(), this::onLogin, () -> IdGenerator.next("PS", 2001));
        flights = new FlightsPanel(rs, this::openSeatSelection);
        bookingPanel = new BookingPanel(rs.getBookingManager(), rs.getPaymentManager().getPricingService());
        bookings = new MyBookingsPanel(bookingService);
        admin = new AdminPanel(rs);

        bookingPanel.setOnBack(() -> Navigator.goTo(Screen.FLIGHTS));
        bookingPanel.setOnProceedToPayment(this::openPaymentForBooking);

        bookings.setOnViewTicket(t -> ticketView.show(t.getTicketId(), t.getBookingId(), t.getPassengerName(),
                t.getFlightId(), t.getRoute(), t.getDepartureText(), t.getSeatNumber(), t.getSeatClass(), t.getPrice()));
        bookings.setOnTrackFlight(id -> { Navigator.goTo(Screen.RADAR); radar.focusFlight(id); });
        bookings.setOnWalletChanged(this::refreshWallet);
        bookings.setOnRequestAddFunds(amount -> openWalletTopUp(amount, Screen.BOOKINGS));
        admin.setOnDataChanged(this::saveQuietly);

        screens.put(Screen.LOGIN, login);
        screens.put(Screen.RADAR, radar);
        screens.put(Screen.FLIGHTS, flights);
        screens.put(Screen.BOOKING, bookingPanel);
        screens.put(Screen.BOOKINGS, bookings);
        screens.put(Screen.PAYMENT, paymentHost);
        screens.put(Screen.ADMIN, admin);
        content.setMinSize(0.0, 0.0);
        content.getChildren().addAll(screens.values());

        shell.setTop(buildTopBar());
        shell.setCenter(content);
        shell.setStyle("-fx-background-color: #0B1626;");
        getChildren().addAll(shell, ticketView);

        Navigator.install(this::show);
        applyTheme(Theme.NAVY_GOLD);
        setUser(null);
        Navigator.goTo(Screen.LOGIN);
    }

    // stops background animations when the window closes
    public void shutdown() {
        abandonCheckout();
        radar.stopAnimation();
        admin.stopAnimation();
    }

    /**
     * Attaches minimize, maximize/restore, close, and top-bar drag behavior for an undecorated window.
     */
    public void attachWindowControls(Stage stage) {
        this.hostStage = stage;
        windowControls.setVisible(stage != null);
        windowControls.setManaged(stage != null);
        if (stage == null) return;

        minWinBtn.setOnMouseClicked(e -> { e.consume(); stage.setIconified(true); });
        maxWinBtn.setOnMouseClicked(e -> {
            e.consume();
            stage.setMaximized(!stage.isMaximized());
            maxWinBtn.setText(stage.isMaximized() ? "\u2750" : "\u25A1");
        });
        closeWinBtn.setOnMouseClicked(e -> { e.consume(); stage.close(); });

        final double[] dragOffset = new double[2];
        topBar.setOnMousePressed(e -> {
            if (e.getClickCount() == 2) {
                stage.setMaximized(!stage.isMaximized());
                maxWinBtn.setText(stage.isMaximized() ? "\u2750" : "\u25A1");
                return;
            }
            if (!stage.isMaximized()) {
                dragOffset[0] = stage.getX() - e.getScreenX();
                dragOffset[1] = stage.getY() - e.getScreenY();
            }
        });
        topBar.setOnMouseDragged(e -> {
            if (!stage.isMaximized()) {
                stage.setX(e.getScreenX() + dragOffset[0]);
                stage.setY(e.getScreenY() + dragOffset[1]);
            }
        });
    }

    // flushes current state to data/*.csv after mutations so changes survive even a sudden exit
    private void saveQuietly() {
        try {
            storage.saveAll(rs);
        } catch (RuntimeException e) {
            System.err.println("Could not auto-save data: " + e.getMessage());
        }
    }

    // login and session

    private void onLogin(Person p) {
        // saves right away so a newly registered passenger is persisted to users.csv
        saveQuietly();
        setUser(p);
        Navigator.goTo(p instanceof Admin ? Screen.ADMIN : Screen.RADAR);
    }

    private void signOut() {
        if (ticketView.isOpen()) ticketView.close();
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

    // full pipeline: flights -> cinema seat map -> payment -> invoice -> boarding pass

    private void openSeatSelection(Flight flight) {
        if (!(user instanceof Passenger passenger) || flight == null) return;
        abandonCheckout();
        bookingPanel.setBookingContext(flight, passenger);
        Navigator.goTo(Screen.BOOKING);
    }

    // BookingPanel already held the seat and created the PENDING booking, so we hand it straight to PaymentPanel
    private void openPaymentForBooking(Booking pending) {
        if (pending == null) return;
        abandonCheckout();
        checkout = pending;
        checkoutPaid = false;
        pendingTicketBookingId = null;

        bookings.refresh();
        var panel = new PaymentPanel(rs.getPaymentManager(), checkout);
        panel.setOnWalletChanged(this::refreshWallet);
        panel.setOnPaymentSuccess(this::onPaid);
        panel.setOnInvoiceClosed(this::onInvoiceClosed);
        panel.applyTheme(currentTheme);
        panel.setOnBack(() -> {
            if (checkoutPaid) {
                Navigator.goTo(Screen.BOOKINGS);
            } else {
                Flight backFlight = checkout != null ? checkout.getFlight() : null;
                abandonCheckout();
                if (backFlight != null && user instanceof Passenger ps) {
                    bookingPanel.setBookingContext(backFlight, ps);
                    Navigator.goTo(Screen.BOOKING);
                } else {
                    Navigator.goTo(Screen.FLIGHTS);
                }
            }
        });
        paymentHost.getChildren().setAll(panel);
        Navigator.goTo(Screen.PAYMENT);
    }

    // opens PaymentPanel in Wallet Top-Up mode so adding funds requires Card or Cash payment
    private void openWalletTopUp(double amount, Screen returnScreen) {
        if (!(user instanceof Passenger passenger)) return;
        abandonCheckout();
        var panel = new PaymentPanel(rs.getPaymentManager(), passenger, amount);
        panel.setOnWalletChanged(this::refreshWallet);
        panel.setOnBack(() -> Navigator.goTo(returnScreen));
        panel.applyTheme(currentTheme);
        paymentHost.getChildren().setAll(panel);
        Navigator.goTo(Screen.PAYMENT);
    }

    private void onPaid(Invoice invoice) {
        Booking b = checkout;
        if (b == null) return;
        if (!UiErrors.run(() -> rs.confirmPaid(b, invoice.getPayment()))) {
            checkout = null;
            pendingTicketBookingId = null;
            Navigator.goTo(Screen.FLIGHTS);
            return;
        }
        checkoutPaid = true;
        pendingTicketBookingId = b.getBookingId();
        rebuildPassport(user instanceof Passenger ps ? ps : null);
        refreshWallet();
    }

    // opens module 3 animated boarding pass after the user closes PaymentPanel's invoice modal
    private void onInvoiceClosed() {
        String bookingId = pendingTicketBookingId;
        pendingTicketBookingId = null;
        Navigator.goTo(Screen.BOOKINGS);
        if (bookingId != null) {
            UiErrors.run(() -> ticketView.show(
                    rs.getBookingManager().getTicket(bookingId),
                    rs.getPaymentManager().getPricingService()));
        }
    }

    private void abandonCheckout() {
        boolean hadPending = checkout != null && !checkoutPaid;
        if (hadPending) {
            rs.abandonCheckout(checkout);
        }
        checkout = null;
        checkoutPaid = false;
        pendingTicketBookingId = null;
        if (hadPending) {
            saveQuietly();
        }
    }

    private void refreshWallet() {
        if (overlay != null) overlay.refreshWalletBalance();
        bookings.refresh();
        saveQuietly();
    }

    // called when a passenger changes a seat or cancels a booking from MyBookingsPanel
    private void onBookingMutated() {
        rebuildPassport(user instanceof Passenger ps ? ps : null);
        if (overlay != null) overlay.refreshWalletBalance();
        saveQuietly();
    }

    // screens

    private void show(Screen target) {
        if (target != Screen.PAYMENT) {
            pendingTicketBookingId = null;
            if (checkout != null && !checkoutPaid) abandonCheckout();
        }
        boolean allowed = switch (target) {
            case LOGIN -> true;
            case ADMIN -> user instanceof Admin;
            default -> user != null && !(user instanceof Admin && target != Screen.RADAR);
        };
        Screen shown = allowed ? target : Screen.LOGIN;
        screens.forEach((s, node) -> { node.setVisible(s == shown); node.setManaged(s == shown); });

        switch (shown) {
            case BOOKINGS -> bookings.refresh();
            case BOOKING -> bookingPanel.refreshSeatMap();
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
        Screen navHighlight = (shown == Screen.BOOKING || shown == Screen.PAYMENT) ? Screen.FLIGHTS : shown;
        navButtons.forEach((s, b) -> b.setStyle(s == navHighlight ? navActiveStyle() : navIdleStyle()));
    }

    private String navIdleStyle() {
        return "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: " + currentTheme.textNav
                + "; -fx-background-color: transparent; -fx-background-radius: 7; -fx-padding: 6 12 6 12;";
    }

    private String navActiveStyle() {
        return "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: " + currentTheme.accentText
                + "; -fx-background-color: " + currentTheme.accent
                + "; -fx-background-radius: 7; -fx-padding: 6 12 6 12;";
    }

    public void applyTheme(Theme theme) {
        if (theme == null) return;
        this.currentTheme = theme;
        setStyle(theme.rootCssVariables());
        shell.setStyle("-fx-background-color: " + theme.bg
                + "; -fx-border-color: " + theme.border + "; -fx-border-width: 1;");
        if (topBar != null) {
            topBar.setStyle("-fx-background-color: " + theme.topBar
                    + "; -fx-border-color: " + theme.border + "; -fx-border-width: 0 0 1 0;");
        }
        brandLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: " + theme.accent + ";");
        userStatus.setStyle("-fx-font-size: 11.5px; -fx-text-fill: " + theme.textNav + "; -fx-padding: 0 8 0 0;");
        themePicker.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-background-color: " + theme.surfaceAlt
                + "; -fx-border-color: " + theme.border + "; -fx-border-radius: 7; -fx-background-radius: 7;");
        styleWindowButtons();

        Screen cur = Navigator.current();
        Screen navHighlight = (cur == Screen.BOOKING || cur == Screen.PAYMENT) ? Screen.FLIGHTS : cur;
        navButtons.forEach((s, b) -> b.setStyle(s == navHighlight ? navActiveStyle() : navIdleStyle()));
        for (Node n : navBar.getChildren()) {
            if (n instanceof Label lbl && !navButtons.containsValue(lbl)) {
                lbl.setStyle(navIdleStyle());
            }
        }

        login.applyTheme(theme);
        radar.applyTheme(theme.light, theme.bg, theme.accent, theme.accentText);
        flights.applyTheme(theme);
        bookingPanel.applyTheme(theme);
        bookings.applyTheme(theme);
        admin.applyTheme(theme);
        for (Node n : paymentHost.getChildren()) {
            if (n instanceof PaymentPanel pp) {
                pp.applyTheme(theme);
            }
        }
    }

    private HBox buildTopBar() {
        brandLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        themePicker.setValue(Theme.NAVY_GOLD);
        themePicker.setCursor(Cursor.HAND);
        themePicker.setPrefWidth(165);
        themePicker.setOnAction(e -> applyTheme(themePicker.getValue()));

        userStatus.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #CBD5E1; -fx-padding: 0 8 0 0;");

        for (Label wb : java.util.List.of(minWinBtn, maxWinBtn, closeWinBtn)) {
            wb.setCursor(Cursor.HAND);
            wb.setAlignment(Pos.CENTER);
            wb.setMinSize(30, 26);
            wb.setPrefSize(30, 26);
        }
        windowControls.getChildren().setAll(minWinBtn, maxWinBtn, closeWinBtn);
        windowControls.setAlignment(Pos.CENTER_RIGHT);
        windowControls.setVisible(hostStage != null);
        windowControls.setManaged(hostStage != null);
        styleWindowButtons();

        topBar = new HBox(10, brandLabel, navBar, spacer, themePicker, userStatus, windowControls);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(10, 12, 10, 16));
        topBar.setStyle("-fx-background-color: #091526; -fx-border-color: #1E324B; -fx-border-width: 0 0 1 0;");
        return topBar;
    }

    private void styleWindowButtons() {
        String idle = "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: " + currentTheme.textNav
                + "; -fx-background-color: transparent; -fx-background-radius: 6;";
        String hover = "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: " + currentTheme.textPrimary
                + "; -fx-background-color: " + currentTheme.surfaceAlt + "; -fx-background-radius: 6;";
        String closeHover = "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF; "
                + "-fx-background-color: #DC2626; -fx-background-radius: 6;";

        for (Label wb : java.util.List.of(minWinBtn, maxWinBtn)) {
            wb.setStyle(idle);
            wb.setOnMouseEntered(e -> wb.setStyle(hover));
            wb.setOnMouseExited(e -> wb.setStyle(idle));
        }
        closeWinBtn.setStyle(idle);
        closeWinBtn.setOnMouseEntered(e -> closeWinBtn.setStyle(closeHover));
        closeWinBtn.setOnMouseExited(e -> closeWinBtn.setStyle(idle));
    }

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
        b.setStyle(navIdleStyle());
        b.setOnMouseClicked(e -> Navigator.goTo(screen));
        navButtons.put(screen, b);
        navBar.getChildren().add(b);
    }

    private void addSignOut() {
        Label b = new Label("Sign out");
        b.setCursor(Cursor.HAND);
        b.setStyle(navIdleStyle());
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
            overlay.setOnWalletChanged(this::refreshWallet);
            overlay.setOnRequestAddFunds(amount -> openWalletTopUp(amount, Screen.RADAR));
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
