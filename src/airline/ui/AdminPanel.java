package airline.ui;

import airline.ReservationSystem;
import airline.booking.Booking;
import airline.booking.BookingStatus;
import airline.flights.Flight;
import airline.payment.Payment;
import airline.payment.PaymentStatus;
import airline.users.Admin;
import airline.users.Passenger;
import airline.users.Person;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/**
 * Executive Admin Dashboard: KPI cards, searchable management tables (Flights, Users, Bookings),
 * live flight state badges, and guarded administrative actions.
 */
public class AdminPanel extends VBox {

    private enum Section { FLIGHTS, USERS, BOOKINGS }

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("dd MMM, HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter CLOCK_FMT =
            DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ENGLISH);

    private static final String ROOT_STYLE = "-fx-background-color: #0B1626;";
    private static final String WORKSPACE_STYLE =
            "-fx-background-color: #0F1D32; -fx-background-radius: 14; "
                    + "-fx-border-color: #1E324B; -fx-border-radius: 14; -fx-border-width: 1.2; "
                    + "-fx-padding: 16;";
    private static final String TAB_ACTIVE =
            "-fx-background-color: #D4AF37; -fx-text-fill: #0B1626; -fx-font-weight: bold; "
                    + "-fx-font-size: 12px; -fx-background-radius: 8; -fx-padding: 8 16 8 16;";
    private static final String TAB_IDLE =
            "-fx-background-color: transparent; -fx-text-fill: #CBD5E1; -fx-font-weight: bold; "
                    + "-fx-font-size: 12px; -fx-background-radius: 8; -fx-padding: 8 16 8 16;";
    private static final String REFRESH_BTN =
            "-fx-background-color: #D4AF37; -fx-text-fill: #0B1626; -fx-font-weight: bold; "
                    + "-fx-font-size: 12px; -fx-background-radius: 8; -fx-padding: 8 16 8 16;";
    private static final String DANGER_BTN =
            "-fx-background-color: #B91C1C; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; "
                    + "-fx-font-size: 12px; -fx-background-radius: 8; -fx-padding: 8 16 8 16;";
    private static final String SEARCH_FIELD_STYLE =
            "-fx-background-color: #13233A; -fx-text-fill: #F8FAFC; -fx-prompt-text-fill: #64748B; "
                    + "-fx-border-color: #243B55; -fx-border-radius: 8; -fx-background-radius: 8; "
                    + "-fx-padding: 7 12 7 12; -fx-font-size: 12px;";

    private final ReservationSystem rs;
    private Theme currentTheme = Theme.NAVY_GOLD;

    private final Label titleLabel = new Label("Admin Dashboard");
    private final Label subtitleLabel = new Label("Fleet operations, passenger directory, and booking oversight");
    private final Label syncLabel = new Label("Synced");
    private final Button refreshBtn = new Button("\u21BB Refresh");
    private final Label flightsStat = kpiValue("#F8FAFC");
    private final Label flightsSub = kpiSub();
    private final Label usersStat = kpiValue("#F8FAFC");
    private final Label usersSub = kpiSub();
    private final Label bookingsStat = kpiValue("#F8FAFC");
    private final Label bookingsSub = kpiSub();
    private final Label revenueStat = kpiValue("#D4AF37");
    private final Label revenueSub = kpiSub();
    private final List<VBox> kpiCards = new ArrayList<>();

    private HBox segmentedBar;
    private VBox workspaceBox;
    private final Button flightsTabBtn = new Button("Flights");
    private final Button usersTabBtn = new Button("Users");
    private final Button bookingsTabBtn = new Button("Bookings");
    private final TextField searchField = new TextField();

    private final TableView<Flight> flightTable = new TableView<>();
    private final TableView<Person> userTable = new TableView<>();
    private final TableView<Booking> bookingTable = new TableView<>();
    private final StackPane tableHost = new StackPane();

    private final Label selectionHint = new Label();
    private final Button actionBtn = new Button();

    private List<Flight> allFlights = new ArrayList<>();
    private List<Person> allUsers = new ArrayList<>();
    private List<Booking> allBookings = new ArrayList<>();
    private Section activeSection = Section.FLIGHTS;
    private Runnable onDataChanged;

    public AdminPanel(ReservationSystem rs) {
        this.rs = rs;
        setSpacing(18);
        setPadding(new Insets(24, 28, 24, 28));
        setStyle(ROOT_STYLE);

        HBox header = buildHeader();
        HBox kpiRow = buildKpiRow();
        VBox workspace = buildWorkspace();
        VBox.setVgrow(workspace, Priority.ALWAYS);

        getChildren().addAll(header, kpiRow, workspace);
        switchSection(Section.FLIGHTS);
        refresh();
    }

    private HBox buildHeader() {
        titleLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #F8FAFC;");
        subtitleLabel.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #94A3B8;");
        VBox titleBox = new VBox(3, titleLabel, subtitleLabel);

        syncLabel.setStyle("-fx-background-color: #13233A; -fx-text-fill: #94A3B8; "
                + "-fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 999; "
                + "-fx-border-color: #1E324B; -fx-border-radius: 999; -fx-padding: 5 12 5 12;");

        refreshBtn.setStyle(REFRESH_BTN);
        refreshBtn.setCursor(Cursor.HAND);
        refreshBtn.setOnAction(e -> refresh());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(12, titleBox, spacer, syncLabel, refreshBtn);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private HBox buildKpiRow() {
        VBox c1 = kpiCard("TOTAL FLIGHTS", flightsStat, flightsSub, "#D4AF37");
        VBox c2 = kpiCard("REGISTERED USERS", usersStat, usersSub, "#38BDF8");
        VBox c3 = kpiCard("CONFIRMED BOOKINGS", bookingsStat, bookingsSub, "#34D399");
        VBox c4 = kpiCard("TOTAL REVENUE", revenueStat, revenueSub, "#F59E0B");
        kpiCards.addAll(List.of(c1, c2, c3, c4));
        HBox row = new HBox(14, c1, c2, c3, c4);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private VBox buildWorkspace() {
        segmentedBar = new HBox(6, flightsTabBtn, usersTabBtn, bookingsTabBtn);
        segmentedBar.setAlignment(Pos.CENTER_LEFT);
        segmentedBar.setPadding(new Insets(4));
        segmentedBar.setStyle("-fx-background-color: #091526; -fx-background-radius: 10; "
                + "-fx-border-color: #1E324B; -fx-border-radius: 10;");

        for (Button b : List.of(flightsTabBtn, usersTabBtn, bookingsTabBtn)) {
            b.setCursor(Cursor.HAND);
        }
        flightsTabBtn.setOnAction(e -> switchSection(Section.FLIGHTS));
        usersTabBtn.setOnAction(e -> switchSection(Section.USERS));
        bookingsTabBtn.setOnAction(e -> switchSection(Section.BOOKINGS));

        searchField.setPromptText("Search by ID, route, name, email, or status...");
        searchField.setPrefWidth(290);
        searchField.setStyle(SEARCH_FIELD_STYLE);
        searchField.textProperty().addListener((obs, oldV, newV) -> applyFilter());

        Region toolSpacer = new Region();
        HBox.setHgrow(toolSpacer, Priority.ALWAYS);
        HBox toolbar = new HBox(12, segmentedBar, toolSpacer, searchField);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        configureFlightTable();
        configureUserTable();
        configureBookingTable();

        tableHost.getChildren().addAll(flightTable, userTable, bookingTable);
        VBox.setVgrow(tableHost, Priority.ALWAYS);

        selectionHint.setStyle("-fx-font-size: 12px; -fx-text-fill: #94A3B8;");
        actionBtn.setStyle(DANGER_BTN);
        actionBtn.setCursor(Cursor.HAND);
        actionBtn.setOnAction(e -> handlePrimaryAction());

        Region footSpacer = new Region();
        HBox.setHgrow(footSpacer, Priority.ALWAYS);
        HBox actionBar = new HBox(12, selectionHint, footSpacer, actionBtn);
        actionBar.setAlignment(Pos.CENTER_LEFT);
        actionBar.setPadding(new Insets(6, 2, 0, 2));

        workspaceBox = new VBox(14, toolbar, tableHost, actionBar);
        workspaceBox.setStyle(WORKSPACE_STYLE);
        workspaceBox.setEffect(new DropShadow(18, 0, 6, Color.rgb(0, 0, 0, 0.35)));
        return workspaceBox;
    }

    private void configureFlightTable() {
        flightTable.getColumns().setAll(List.of(
                monoCol("Flight ID", 95, Flight::getFlightId),
                col("Route", 130, f -> f.getOrigin() + " \u2192 " + f.getDestination()),
                badgeCol("Status", 115, this::flightStateLabel),
                col("Type", 110, Flight::getFlightType),
                col("Departs", 125, f -> f.getDepartureTime().format(TIME_FMT)),
                col("Arrives", 125, f -> f.getArrivalTime().format(TIME_FMT)),
                col("Aircraft", 145, f -> f.getAircraft().getModel()),
                col("Base Price", 95, f -> String.format(Locale.US, "$%.2f", f.calculatePrice()))
        ));
        styleTable(flightTable, "No flights match your filter.");
        flightTable.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> updateActionBar());
    }

    private void configureUserTable() {
        userTable.getColumns().setAll(List.of(
                monoCol("User ID", 95, Person::getId),
                col("Full Name", 180, Person::getName),
                col("Email", 210, Person::getEmail),
                badgeCol("Role", 115, p -> p.getRole().toUpperCase(Locale.ROOT)),
                col("Wallet Balance", 120, p -> p instanceof Passenger ps
                        ? String.format(Locale.US, "$%,.2f", ps.getWalletBalance())
                        : "\u2014")
        ));
        styleTable(userTable, "No users match your filter.");
        userTable.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> updateActionBar());
    }

    private void configureBookingTable() {
        bookingTable.getColumns().setAll(List.of(
                monoCol("Booking ID", 100, Booking::getBookingId),
                col("Passenger", 155, b -> b.getPassenger().getName()),
                monoCol("Flight", 90, b -> b.getFlight().getFlightId()),
                col("Route", 125, b -> b.getFlight().getOrigin() + " \u2192 " + b.getFlight().getDestination()),
                monoCol("Seat", 70, b -> b.getSeat().getSeatNumber()),
                badgeCol("Flight State", 115, b -> flightStateLabel(b.getFlight())),
                badgeCol("Status", 115, b -> b.getStatus().name())
        ));
        styleTable(bookingTable, "No bookings match your filter.");
        bookingTable.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> updateActionBar());
    }

    private static <T> void styleTable(TableView<T> table, String emptyMsg) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setFixedCellSize(36);
        table.setStyle("-fx-background-radius: 10; -fx-border-color: #1E324B; -fx-border-radius: 10;");
        Label placeholder = new Label(emptyMsg);
        placeholder.setStyle("-fx-text-fill: #64748B; -fx-font-size: 13px;");
        table.setPlaceholder(placeholder);
    }

    private void switchSection(Section section) {
        this.activeSection = section;
        styleTabButtons();

        flightTable.setVisible(section == Section.FLIGHTS);
        flightTable.setManaged(section == Section.FLIGHTS);
        userTable.setVisible(section == Section.USERS);
        userTable.setManaged(section == Section.USERS);
        bookingTable.setVisible(section == Section.BOOKINGS);
        bookingTable.setManaged(section == Section.BOOKINGS);

        applyFilter();
        updateActionBar();
    }

    private void styleTabButtons() {
        Theme t = currentTheme;
        String active = "-fx-background-color: " + t.accent + "; -fx-text-fill: " + t.accentText
                + "; -fx-font-weight: bold; -fx-font-size: 12px; -fx-background-radius: 8; -fx-padding: 8 16 8 16;";
        String idle = "-fx-background-color: transparent; -fx-text-fill: " + t.textNav
                + "; -fx-font-weight: bold; -fx-font-size: 12px; -fx-background-radius: 8; -fx-padding: 8 16 8 16;";
        flightsTabBtn.setStyle(activeSection == Section.FLIGHTS ? active : idle);
        usersTabBtn.setStyle(activeSection == Section.USERS ? active : idle);
        bookingsTabBtn.setStyle(activeSection == Section.BOOKINGS ? active : idle);
    }

    public void applyTheme(Theme theme) {
        if (theme == null) return;
        this.currentTheme = theme;
        setStyle("-fx-background-color: " + theme.bg + ";");
        titleLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: " + theme.textPrimary + ";");
        subtitleLabel.setStyle("-fx-font-size: 12.5px; -fx-text-fill: " + theme.textMuted + ";");
        syncLabel.setStyle("-fx-background-color: " + theme.surfaceAlt + "; -fx-text-fill: " + theme.textMuted
                + "; -fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 999; "
                + "-fx-border-color: " + theme.border + "; -fx-border-radius: 999; -fx-padding: 5 12 5 12;");
        refreshBtn.setStyle("-fx-background-color: " + theme.accent + "; -fx-text-fill: " + theme.accentText
                + "; -fx-font-weight: bold; -fx-font-size: 12px; -fx-background-radius: 8; -fx-padding: 8 16 8 16;");

        for (Label v : List.of(flightsStat, usersStat, bookingsStat)) {
            v.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: " + theme.textPrimary + ";");
        }
        revenueStat.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: " + theme.accent + ";");
        for (Label s : List.of(flightsSub, usersSub, bookingsSub, revenueSub)) {
            s.setStyle("-fx-font-size: 11px; -fx-text-fill: " + theme.textMuted + ";");
        }
        String cardStyle = "-fx-background-color: " + theme.surface + "; -fx-background-radius: 12; "
                + "-fx-border-color: " + theme.border + "; -fx-border-radius: 12; -fx-border-width: 1;";
        for (VBox card : kpiCards) {
            card.setStyle(cardStyle);
        }

        workspaceBox.setStyle("-fx-background-color: " + theme.surface + "; -fx-background-radius: 14; "
                + "-fx-border-color: " + theme.border + "; -fx-border-radius: 14; -fx-border-width: 1.2; -fx-padding: 16;");
        segmentedBar.setStyle("-fx-background-color: " + theme.topBar + "; -fx-background-radius: 10; "
                + "-fx-border-color: " + theme.border + "; -fx-border-radius: 10;");
        searchField.setStyle("-fx-background-color: " + theme.surfaceAlt + "; -fx-text-fill: " + theme.textPrimary
                + "; -fx-prompt-text-fill: " + theme.textMuted + "; -fx-border-color: " + theme.border
                + "; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 7 12 7 12; -fx-font-size: 12px;");
        selectionHint.setStyle("-fx-font-size: 12px; -fx-text-fill: " + theme.textMuted + ";");
        for (TableView<?> tbl : List.of(flightTable, userTable, bookingTable)) {
            tbl.setStyle("-fx-background-radius: 10; -fx-border-color: " + theme.border + "; -fx-border-radius: 10;");
        }
        styleTabButtons();
    }

    /**
     * Reloads KPI metrics and all management tables from {@link ReservationSystem}.
     */
    public void refresh() {
        allFlights = new ArrayList<>(rs.getFlightManager().getAllFlights());
        allFlights.sort((a, b) -> a.getFlightId().compareToIgnoreCase(b.getFlightId()));
        allUsers = new ArrayList<>(rs.getUserManager().getAllUsers());
        allUsers.sort((a, b) -> a.getId().compareToIgnoreCase(b.getId()));
        allBookings = new ArrayList<>(rs.getBookingManager().getAllBookings());
        allBookings.sort((a, b) -> b.getBookingId().compareToIgnoreCase(a.getBookingId()));

        LocalDateTime now = LocalDateTime.now();
        long inAir = 0;
        long scheduled = 0;
        long landed = 0;
        for (Flight f : allFlights) {
            if (!now.isBefore(f.getArrivalTime())) {
                landed++;
            } else if (!now.isBefore(f.getDepartureTime())) {
                inAir++;
            } else {
                scheduled++;
            }
        }

        long admins = allUsers.stream().filter(u -> u instanceof Admin).count();
        long passengers = allUsers.size() - admins;

        long confirmed = allBookings.stream().filter(b -> b.getStatus() == BookingStatus.CONFIRMED).count();
        long pending = allBookings.stream().filter(b -> b.getStatus() == BookingStatus.PENDING).count();
        long cancelled = allBookings.stream().filter(b -> b.getStatus() == BookingStatus.CANCELLED).count();

        double revenue = 0.0;
        int completedPayments = 0;
        for (Payment p : rs.getPaymentManager().getAllPayments()) {
            if (p.getStatus() == PaymentStatus.COMPLETED) {
                revenue += p.getAmount();
                completedPayments++;
            }
        }

        flightsStat.setText(String.valueOf(allFlights.size()));
        flightsSub.setText(inAir + " in air \u00B7 " + scheduled + " scheduled \u00B7 " + landed + " landed");

        usersStat.setText(String.valueOf(allUsers.size()));
        usersSub.setText(passengers + " passengers \u00B7 " + admins + (admins == 1 ? " admin" : " admins"));

        bookingsStat.setText(String.valueOf(confirmed));
        bookingsSub.setText(pending + " pending \u00B7 " + cancelled + " cancelled");

        revenueStat.setText(String.format(Locale.US, "$%,.2f", revenue));
        revenueSub.setText("From " + completedPayments + (completedPayments == 1 ? " completed payment" : " completed payments"));

        flightsTabBtn.setText("Flights (" + allFlights.size() + ")");
        usersTabBtn.setText("Users (" + allUsers.size() + ")");
        bookingsTabBtn.setText("Bookings (" + allBookings.size() + ")");
        syncLabel.setText("Synced " + LocalTime.now().format(CLOCK_FMT));

        applyFilter();
        updateActionBar();
    }

    private void applyFilter() {
        String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);

        List<Flight> filteredFlights = new ArrayList<>();
        for (Flight f : allFlights) {
            if (q.isEmpty() || containsAny(q,
                    f.getFlightId(), f.getOrigin(), f.getDestination(),
                    f.getFlightType(), f.getAircraft().getModel(), flightStateLabel(f))) {
                filteredFlights.add(f);
            }
        }
        flightTable.getItems().setAll(filteredFlights);

        List<Person> filteredUsers = new ArrayList<>();
        for (Person p : allUsers) {
            if (q.isEmpty() || containsAny(q, p.getId(), p.getName(), p.getEmail(), p.getRole())) {
                filteredUsers.add(p);
            }
        }
        userTable.getItems().setAll(filteredUsers);

        List<Booking> filteredBookings = new ArrayList<>();
        for (Booking b : allBookings) {
            if (q.isEmpty() || containsAny(q,
                    b.getBookingId(), b.getPassenger().getName(), b.getFlight().getFlightId(),
                    b.getFlight().getOrigin(), b.getFlight().getDestination(),
                    b.getSeat().getSeatNumber(), b.getStatus().name(), flightStateLabel(b.getFlight()))) {
                filteredBookings.add(b);
            }
        }
        bookingTable.getItems().setAll(filteredBookings);
    }

    private void updateActionBar() {
        switch (activeSection) {
            case FLIGHTS -> {
                actionBtn.setText("Remove Selected Flight");
                Flight f = flightTable.getSelectionModel().getSelectedItem();
                if (f == null) {
                    selectionHint.setText("Select a flight row to remove it from the schedule.");
                    actionBtn.setDisable(true);
                } else {
                    selectionHint.setText("Selected: " + f.getFlightId() + " (" + f.getOrigin()
                            + " \u2192 " + f.getDestination() + ") \u00B7 " + flightStateLabel(f));
                    actionBtn.setDisable(false);
                }
            }
            case USERS -> {
                actionBtn.setText("Remove Selected Passenger");
                Person p = userTable.getSelectionModel().getSelectedItem();
                if (p == null) {
                    selectionHint.setText("Select a passenger row to remove their account.");
                    actionBtn.setDisable(true);
                } else if (!(p instanceof Passenger)) {
                    selectionHint.setText("Selected: " + p.getName() + " (Admin accounts cannot be removed here).");
                    actionBtn.setDisable(true);
                } else {
                    selectionHint.setText("Selected: " + p.getId() + " \u00B7 " + p.getName() + " (" + p.getRole() + ")");
                    actionBtn.setDisable(false);
                }
            }
            case BOOKINGS -> {
                actionBtn.setText("Cancel Selected Booking");
                Booking b = bookingTable.getSelectionModel().getSelectedItem();
                if (b == null) {
                    selectionHint.setText("Select an active booking to cancel and refund if paid.");
                    actionBtn.setDisable(true);
                } else if (b.getStatus() == BookingStatus.CANCELLED) {
                    selectionHint.setText("Selected: " + b.getBookingId() + " is already cancelled.");
                    actionBtn.setDisable(true);
                } else {
                    String restriction = b.getStatus() == BookingStatus.CONFIRMED
                            ? rs.getBookingManager().getModificationRestriction(b, "cancel")
                            : null;
                    if (restriction != null) {
                        selectionHint.setText("\uD83D\uDD12 " + restriction);
                        actionBtn.setDisable(true);
                    } else {
                        selectionHint.setText("Selected: " + b.getBookingId() + " \u00B7 "
                                + b.getPassenger().getName() + " on " + b.getFlight().getFlightId()
                                + " (Seat " + b.getSeat().getSeatNumber() + ")");
                        actionBtn.setDisable(false);
                    }
                }
            }
        }
    }

    private void handlePrimaryAction() {
        switch (activeSection) {
            case FLIGHTS -> removeFlight();
            case USERS -> removeUser();
            case BOOKINGS -> cancelBooking();
        }
    }

    /**
     * Kept as a no-op for compatibility with {@link MainFrame#shutdown()} after removing the spinning radar.
     */
    public void stopAnimation() {
        // No background animation in the redesigned AdminPanel.
    }

    /**
     * Notifies {@link MainFrame} when admin mutates flights, users, or bookings so CSV stays in sync.
     */
    public void setOnDataChanged(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged;
    }

    private void notifyDataChanged() {
        if (onDataChanged != null) {
            onDataChanged.run();
        }
    }

    private void removeFlight() {
        Flight f = flightTable.getSelectionModel().getSelectedItem();
        if (f != null && confirm("Remove flight " + f.getFlightId() + "?")
                && UiErrors.run(() -> rs.getFlightManager().removeFlight(f.getFlightId()))) {
            refresh();
            notifyDataChanged();
        }
    }

    private void removeUser() {
        Person p = userTable.getSelectionModel().getSelectedItem();
        if (p == null) return;
        if (!(p instanceof Passenger)) {
            new Alert(Alert.AlertType.INFORMATION, "Only passengers can be removed here.").showAndWait();
            return;
        }
        if (confirm("Remove passenger " + p.getName() + "?")
                && UiErrors.run(() -> rs.getUserManager().removeUser(p.getId()))) {
            refresh();
            notifyDataChanged();
        }
    }

    private void cancelBooking() {
        Booking b = bookingTable.getSelectionModel().getSelectedItem();
        if (b != null && confirm("Cancel booking " + b.getBookingId() + " (refunds if paid)?")
                && UiErrors.run(() -> rs.cancelBooking(b.getBookingId()))) {
            refresh();
            notifyDataChanged();
        }
    }

    private String flightStateLabel(Flight f) {
        LocalDateTime now = LocalDateTime.now();
        if (!now.isBefore(f.getArrivalTime())) {
            return "LANDED";
        }
        if (!now.isBefore(f.getDepartureTime())) {
            return "IN AIR";
        }
        return "SCHEDULED";
    }

    private static boolean containsAny(String needle, String... haystacks) {
        for (String h : haystacks) {
            if (h != null && h.toLowerCase(Locale.ROOT).contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static boolean confirm(String msg) {
        return new Alert(Alert.AlertType.CONFIRMATION, msg)
                .showAndWait()
                .filter(bt -> bt == ButtonType.OK)
                .isPresent();
    }

    private static <T> TableColumn<T, String> col(String name, double w, Function<T, String> f) {
        TableColumn<T, String> c = new TableColumn<>(name);
        c.setPrefWidth(w);
        c.setCellValueFactory(cd -> new SimpleStringProperty(f.apply(cd.getValue())));
        c.setCellFactory(tc -> new TableCell<>() {
            {
                setAlignment(Pos.CENTER_LEFT);
                setPadding(new Insets(0, 12, 0, 16));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
            }
        });
        return c;
    }

    private static <T> TableColumn<T, String> monoCol(String name, double w, Function<T, String> f) {
        TableColumn<T, String> c = new TableColumn<>(name);
        c.setPrefWidth(w);
        c.setCellValueFactory(cd -> new SimpleStringProperty(f.apply(cd.getValue())));
        c.setCellFactory(tc -> new TableCell<>() {
            {
                setAlignment(Pos.CENTER_LEFT);
                setPadding(new Insets(0, 12, 0, 16));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-weight: bold;");
                }
            }
        });
        return c;
    }

    private static <T> TableColumn<T, String> badgeCol(String name, double w, Function<T, String> f) {
        TableColumn<T, String> c = new TableColumn<>(name);
        c.setPrefWidth(w);
        c.setCellValueFactory(cd -> new SimpleStringProperty(f.apply(cd.getValue())));
        c.setCellFactory(tc -> new TableCell<>() {
            private final Label pill = new Label();
            {
                setAlignment(Pos.CENTER_LEFT);
                setPadding(new Insets(0, 12, 0, 16));
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    pill.setText("IN AIR".equals(item) ? "\u2708 IN AIR" : item);
                    pill.setStyle(badgeStyle(item));
                    setGraphic(pill);
                    setText(null);
                }
            }
        });
        return c;
    }

    private static String badgeStyle(String value) {
        String base = "-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-background-radius: 999; "
                + "-fx-padding: 3 10 3 10;";
        return switch (value.toUpperCase(Locale.ROOT)) {
            case "CONFIRMED", "SCHEDULED" ->
                    base + "-fx-background-color: #064E3B; -fx-text-fill: #6EE7B7;";
            case "IN AIR", "PENDING", "VIP" ->
                    base + "-fx-background-color: #78350F; -fx-text-fill: #FCD34D;";
            case "ADMIN" ->
                    base + "-fx-background-color: #D4AF37; -fx-text-fill: #0B1626;";
            case "FREQUENT", "FREQUENT FLYER" ->
                    base + "-fx-background-color: #1E3A5F; -fx-text-fill: #7DD3FC;";
            case "CANCELLED" ->
                    base + "-fx-background-color: #7F1D1D; -fx-text-fill: #FCA5A5;";
            default ->
                    base + "-fx-background-color: #1E293B; -fx-text-fill: #CBD5E1;";
        };
    }

    private static Label kpiValue(String colorHex) {
        Label l = new Label("0");
        l.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: " + colorHex + ";");
        return l;
    }

    private static Label kpiSub() {
        Label l = new Label("");
        l.setStyle("-fx-font-size: 11px; -fx-text-fill: #94A3B8;");
        return l;
    }

    private static VBox kpiCard(String caption, Label value, Label sub, String accentHex) {
        Region accentBar = new Region();
        accentBar.setPrefHeight(3);
        accentBar.setMaxWidth(Double.MAX_VALUE);
        accentBar.setStyle("-fx-background-color: " + accentHex + "; -fx-background-radius: 12 12 0 0;");

        Label capLabel = new Label(caption);
        capLabel.setStyle("-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: #94A3B8;");

        VBox body = new VBox(5, capLabel, value, sub);
        body.setPadding(new Insets(14, 18, 16, 18));

        VBox card = new VBox(accentBar, body);
        card.setStyle("-fx-background-color: #112238; -fx-background-radius: 12; "
                + "-fx-border-color: #1F3654; -fx-border-radius: 12; -fx-border-width: 1;");
        card.setEffect(new DropShadow(14, 0, 4, Color.rgb(0, 0, 0, 0.28)));
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }
}
