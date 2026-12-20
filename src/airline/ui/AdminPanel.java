package airline.ui;

import airline.ReservationSystem;
import airline.booking.Booking;
import airline.booking.BookingStatus;
import airline.exceptions.InvalidInputException;
import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.CharterFlight;
import airline.flights.DomesticFlight;
import airline.flights.Flight;
import airline.flights.InternationalFlight;
import airline.payment.Payment;
import airline.payment.PaymentStatus;
import airline.users.Admin;
import airline.users.Passenger;
import airline.users.Person;
import airline.util.IdGenerator;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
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
    private final Button addFlightBtn = new Button("+ Add Flight");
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

        addFlightBtn.setStyle(REFRESH_BTN);
        addFlightBtn.setCursor(Cursor.HAND);
        addFlightBtn.setOnAction(e -> openAddFlightDialog());

        refreshBtn.setStyle(REFRESH_BTN);
        refreshBtn.setCursor(Cursor.HAND);
        refreshBtn.setOnAction(e -> refresh());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(10, titleBox, spacer, syncLabel, addFlightBtn, refreshBtn);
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
        addFlightBtn.setStyle("-fx-background-color: " + theme.accent + "; -fx-text-fill: " + theme.accentText
                + "; -fx-font-weight: bold; -fx-font-size: 12px; -fx-background-radius: 8; -fx-padding: 8 16 8 16;");
        refreshBtn.setStyle("-fx-background-color: " + theme.surfaceAlt + "; -fx-text-fill: " + theme.textPrimary
                + "; -fx-border-color: " + theme.border + "; -fx-border-radius: 8; -fx-font-weight: bold; "
                + "-fx-font-size: 12px; -fx-background-radius: 8; -fx-padding: 8 16 8 16;");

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
                } else if ("IN AIR".equals(flightStateLabel(f))) {
                    selectionHint.setText("\uD83D\uDD12 Cannot remove " + f.getFlightId()
                            + " (" + f.getOrigin() + " \u2192 " + f.getDestination()
                            + "): flight is currently in the air.");
                    actionBtn.setDisable(true);
                } else if (hasBookingsForFlight(f.getFlightId())) {
                    selectionHint.setText("\uD83D\uDD12 Cannot remove " + f.getFlightId()
                            + ": bookings exist for this flight (even cancelled ones are kept for history).");
                    actionBtn.setDisable(true);
                } else {
                    String charterNote = "";
                    if (f instanceof CharterFlight cf) {
                        int booked = rs.getBookingManager().getConfirmedPassengerCount(f.getFlightId());
                        charterNote = " \u00B7 Charter min: " + booked + "/" + cf.getMinPassengers()
                                + (booked >= cf.getMinPassengers() ? " (met)" : " (below min)");
                    }
                    selectionHint.setText("Selected: " + f.getFlightId() + " (" + f.getOrigin()
                            + " \u2192 " + f.getDestination() + ") \u00B7 " + flightStateLabel(f) + charterNote);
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
                } else if (hasBookingsForPassenger(p.getId())) {
                    selectionHint.setText("\uD83D\uDD12 Cannot remove " + p.getName()
                            + ": bookings exist for this passenger.");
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

    private void openAddFlightDialog() {
        Dialog<Flight> dialog = new Dialog<>();
        dialog.initStyle(StageStyle.UNDECORATED);
        if (getScene() != null && getScene().getWindow() != null) {
            dialog.initOwner(getScene().getWindow());
        }
        dialog.setTitle("Schedule New Flight");
        dialog.setHeaderText(null);
        dialog.setGraphic(null);

        ButtonType createType = new ButtonType("Schedule Flight", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(createType, ButtonType.CANCEL);

        var airports = FXCollections.observableArrayList(
                "CAI", "LHR", "DXB", "IST", "SSH", "JFK", "LAX", "CDG",
                "NRT", "GRU", "RUH", "JED", "SIN", "SYD", "MAD", "FCO", "SVO");

        ComboBox<String> typeBox = new ComboBox<>(
                FXCollections.observableArrayList("International", "Domestic", "Charter"));
        typeBox.setValue("International");
        typeBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> originBox = new ComboBox<>(airports);
        originBox.setEditable(true);
        originBox.setValue("CAI");
        originBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> destBox = new ComboBox<>(airports);
        destBox.setEditable(true);
        destBox.setValue("CDG");
        destBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> airlineBox = new ComboBox<>(FXCollections.observableArrayList(
                "EgyptAir (MS)", "Emirates (EK)", "British Airways (BA)",
                "All Nippon Airways (NH)", "Nile Executive Charter (NX)"));
        airlineBox.setValue("EgyptAir (MS)");
        airlineBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> aircraftBox = new ComboBox<>(FXCollections.observableArrayList(
                "Airbus A320 (180 seats)", "Boeing 787-9 (240 seats)",
                "Boeing 777-300ER (300 seats)", "Gulfstream G650 (18 seats)"));
        aircraftBox.setValue("Boeing 787-9 (240 seats)");
        aircraftBox.setMaxWidth(Double.MAX_VALUE);

        DatePicker depDate = new DatePicker(LocalDate.now().plusDays(1));
        depDate.setMaxWidth(Double.MAX_VALUE);
        depDate.setDayCellFactory(picker -> new javafx.scene.control.DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                if (item != null && item.isBefore(LocalDate.now())) {
                    setDisable(true);
                }
            }
        });
        TextField depTimeField = new TextField("10:00");
        depTimeField.setPromptText("HH:mm");
        TextField durationField = new TextField("4.5");
        durationField.setPromptText("Hours");
        TextField priceField = new TextField("450.00");
        priceField.setPromptText("USD");

        // Type-specific fields
        TextField taxField = new TextField("85.00");
        CheckBox visaCheck = new CheckBox("Visa Required");
        visaCheck.setSelected(true);
        visaCheck.setStyle("-fx-text-fill: " + currentTheme.textPrimary + "; -fx-font-weight: bold;");
        HBox intlBox = new HBox(10, dialogLabel("Intl Tax ($):"), taxField, visaCheck);
        intlBox.setAlignment(Pos.CENTER_LEFT);

        TextField charterFeeField = new TextField("2500.00");
        TextField minPaxField = new TextField("6");
        HBox charterBox = new HBox(10, dialogLabel("Charter Fee ($):"), charterFeeField, dialogLabel("Min Pax:"), minPaxField);
        charterBox.setAlignment(Pos.CENTER_LEFT);
        charterBox.setVisible(false);
        charterBox.setManaged(false);

        String fStyle = dialogFieldStyle();
        for (TextField tf : List.of(depTimeField, durationField, priceField, taxField, charterFeeField, minPaxField)) {
            tf.setStyle(fStyle);
        }
        originBox.getEditor().setStyle("-fx-background-color: transparent; -fx-text-fill: " + currentTheme.textPrimary + ";");
        destBox.getEditor().setStyle("-fx-background-color: transparent; -fx-text-fill: " + currentTheme.textPrimary + ";");

        typeBox.setOnAction(e -> {
            String t = typeBox.getValue();
            boolean isIntl = "International".equals(t);
            boolean isCharter = "Charter".equals(t);
            intlBox.setVisible(isIntl);
            intlBox.setManaged(isIntl);
            charterBox.setVisible(isCharter);
            charterBox.setManaged(isCharter);
            if (isCharter) {
                aircraftBox.setValue("Gulfstream G650 (18 seats)");
                airlineBox.setValue("Nile Executive Charter (NX)");
            }
            dialog.getDialogPane().getScene().getWindow().sizeToScene();
        });

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(16, 20, 12, 20));
        grid.setStyle("-fx-background-color: " + currentTheme.bg + ";");

        grid.add(dialogLabel("Flight Type:"), 0, 0);   grid.add(typeBox, 1, 0, 3, 1);
        grid.add(dialogLabel("Origin:"), 0, 1);        grid.add(originBox, 1, 1);
        grid.add(dialogLabel("Destination:"), 2, 1);   grid.add(destBox, 3, 1);
        grid.add(dialogLabel("Airline:"), 0, 2);       grid.add(airlineBox, 1, 2, 3, 1);
        grid.add(dialogLabel("Aircraft:"), 0, 3);      grid.add(aircraftBox, 1, 3, 3, 1);
        grid.add(dialogLabel("Departure Date:"), 0, 4);grid.add(depDate, 1, 4);
        grid.add(dialogLabel("Time (HH:mm):"), 2, 4);  grid.add(depTimeField, 3, 4);
        grid.add(dialogLabel("Duration (hrs):"), 0, 5);grid.add(durationField, 1, 5);
        grid.add(dialogLabel("Base Price ($):"), 2, 5);grid.add(priceField, 3, 5);
        grid.add(intlBox, 0, 6, 4, 1);
        grid.add(charterBox, 0, 7, 4, 1);

        VBox wrapper = new VBox(0, buildCustomDialogHeader("✈  Schedule New Flight", dialog), grid);
        wrapper.setStyle("-fx-background-color: " + currentTheme.bg + ";");
        dialog.getDialogPane().setContent(wrapper);
        dialog.getDialogPane().setPadding(Insets.EMPTY);
        styleDialogPane(dialog.getDialogPane(), false);
        dialog.setOnShowing(e -> styleDialogPane(dialog.getDialogPane(), false));

        final Flight[] created = new Flight[1];
        Button okBtn = (Button) dialog.getDialogPane().lookupButton(createType);
        okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
            boolean ok = UiErrors.run(() -> {
                String orig = originBox.getEditor().getText().trim().toUpperCase(Locale.ROOT);
                String dest = destBox.getEditor().getText().trim().toUpperCase(Locale.ROOT);
                if (orig.isBlank() || dest.isBlank()) {
                    throw new InvalidInputException("Origin and destination codes are required.");
                }
                if (orig.equalsIgnoreCase(dest)) {
                    throw new InvalidInputException("Origin and destination must be different.");
                }
                LocalDate date = depDate.getValue();
                if (date == null) {
                    throw new InvalidInputException("Please select a departure date.");
                }
                LocalTime time;
                try {
                    time = LocalTime.parse(depTimeField.getText().trim());
                } catch (Exception ex) {
                    throw new InvalidInputException("Departure time must be in HH:mm format (e.g. 14:30).");
                }
                double durationHrs;
                double basePrice;
                try {
                    durationHrs = Double.parseDouble(durationField.getText().trim());
                    basePrice = Double.parseDouble(priceField.getText().trim());
                } catch (NumberFormatException ex) {
                    throw new InvalidInputException("Duration and Base Price must be valid numbers.");
                }
                if (durationHrs <= 0.0 || basePrice <= 0.0) {
                    throw new InvalidInputException("Duration and Base Price must be positive.");
                }

                LocalDateTime dep = LocalDateTime.of(date, time);
                if (!dep.isAfter(LocalDateTime.now())) {
                    throw new InvalidInputException("Departure date and time must be in the future.");
                }
                LocalDateTime arr = dep.plusMinutes(Math.round(durationHrs * 60.0));
                Airline airline = parseAirline(airlineBox.getValue());
                Aircraft aircraft = parseAircraft(aircraftBox.getValue());
                String flightId = IdGenerator.next("FL", 1001);

                String t = typeBox.getValue();
                Flight flight;
                if ("Domestic".equals(t)) {
                    flight = new DomesticFlight(flightId, orig, dest, dep, arr, basePrice, aircraft, airline);
                } else if ("Charter".equals(t)) {
                    double fee;
                    int minPax;
                    try {
                        fee = Double.parseDouble(charterFeeField.getText().trim());
                    } catch (NumberFormatException ex) {
                        throw new InvalidInputException("Charter Fee must be a valid number.");
                    }
                    try {
                        minPax = Integer.parseInt(minPaxField.getText().trim());
                    } catch (NumberFormatException ex) {
                        throw new InvalidInputException("Min Passengers must be a valid whole number.");
                    }
                    if (minPax > aircraft.getSeatCapacity()) {
                        throw new InvalidInputException("Min Passengers (" + minPax
                                + ") cannot exceed aircraft capacity (" + aircraft.getSeatCapacity() + ").");
                    }
                    flight = new CharterFlight(flightId, orig, dest, dep, arr, basePrice, aircraft, airline, fee, minPax);
                } else {
                    double tax;
                    try {
                        tax = Double.parseDouble(taxField.getText().trim());
                    } catch (NumberFormatException ex) {
                        throw new InvalidInputException("International Tax must be a valid number.");
                    }
                    flight = new InternationalFlight(
                            flightId, orig, dest, dep, arr, basePrice, aircraft, airline, visaCheck.isSelected(), tax);
                }

                rs.getFlightManager().addFlight(flight);
                created[0] = flight;
            });
            if (!ok) {
                ev.consume();
            }
        });

        dialog.setResultConverter(bt -> bt == createType ? created[0] : null);
        dialog.showAndWait().ifPresent(f -> {
            refresh();
            notifyDataChanged();
        });
    }

    private static Airline parseAirline(String label) {
        if (label == null) return new Airline("EgyptAir", "MS");
        return switch (label) {
            case "Emirates (EK)" -> new Airline("Emirates", "EK");
            case "British Airways (BA)" -> new Airline("British Airways", "BA");
            case "All Nippon Airways (NH)" -> new Airline("All Nippon Airways", "NH");
            case "Nile Executive Charter (NX)" -> new Airline("Nile Executive Charter", "NX");
            default -> new Airline("EgyptAir", "MS");
        };
    }

    private static Aircraft parseAircraft(String label) {
        if (label == null) return new Aircraft("Boeing 787-9", 240, 9);
        return switch (label) {
            case "Airbus A320 (180 seats)" -> new Aircraft("Airbus A320", 180, 6);
            case "Boeing 777-300ER (300 seats)" -> new Aircraft("Boeing 777-300ER", 300, 10);
            case "Gulfstream G650 (18 seats)" -> new Aircraft("Gulfstream G650", 18, 2);
            default -> new Aircraft("Boeing 787-9", 240, 9);
        };
    }

    private boolean hasBookingsForFlight(String flightId) {
        if (flightId == null) return false;
        for (Booking b : rs.getBookingManager().getAllBookings()) {
            if (b.getFlight() != null && flightId.equalsIgnoreCase(b.getFlight().getFlightId())) {
                return true;
            }
        }
        return false;
    }

    private boolean hasBookingsForPassenger(String passengerId) {
        if (passengerId == null) return false;
        for (Booking b : rs.getBookingManager().getAllBookings()) {
            if (b.getPassenger() != null && passengerId.equalsIgnoreCase(b.getPassenger().getId())) {
                return true;
            }
        }
        return false;
    }

    private void removeFlight() {
        Flight f = flightTable.getSelectionModel().getSelectedItem();
        if (f == null) return;
        if ("IN AIR".equals(flightStateLabel(f))) {
            UiErrors.run(() -> {
                throw new InvalidInputException(
                        "Cannot remove flight " + f.getFlightId() + ": the flight is currently in the air.");
            });
            return;
        }
        if (hasBookingsForFlight(f.getFlightId())) {
            UiErrors.run(() -> {
                throw new InvalidInputException(
                        "Cannot remove flight " + f.getFlightId() + ": bookings exist for this flight.");
            });
            return;
        }
        if (confirm("Remove Flight", "Remove flight " + f.getFlightId()
                + " (" + f.getOrigin() + " \u2192 " + f.getDestination() + ") from the schedule?")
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
        if (hasBookingsForPassenger(p.getId())) {
            UiErrors.run(() -> {
                throw new InvalidInputException(
                        "Cannot remove passenger " + p.getName() + ": bookings exist for this passenger.");
            });
            return;
        }
        if (confirm("Remove Passenger", "Remove passenger " + p.getName() + " (" + p.getId() + ")?")
                && UiErrors.run(() -> rs.getUserManager().removeUser(p.getId()))) {
            refresh();
            notifyDataChanged();
        }
    }

    private void cancelBooking() {
        Booking b = bookingTable.getSelectionModel().getSelectedItem();
        if (b != null && confirm("Cancel Booking", "Cancel booking " + b.getBookingId() + " (refunds if paid)?")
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

    private boolean confirm(String heading, String msg) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initStyle(StageStyle.UNDECORATED);
        if (getScene() != null && getScene().getWindow() != null) {
            dialog.initOwner(getScene().getWindow());
        }
        dialog.setTitle(heading);
        dialog.setHeaderText(null);
        dialog.setGraphic(null);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Label body = new Label(msg);
        body.setWrapText(true);
        body.setMaxWidth(360);
        body.setStyle("-fx-font-size: 13px; -fx-text-fill: " + currentTheme.textPrimary + ";");
        VBox bodyWrap = new VBox(body);
        bodyWrap.setPadding(new Insets(18, 22, 12, 22));

        VBox wrapper = new VBox(0, buildCustomDialogHeader(heading, dialog), bodyWrap);
        wrapper.setStyle("-fx-background-color: " + currentTheme.bg + ";");
        dialog.getDialogPane().setContent(wrapper);
        dialog.getDialogPane().setPadding(Insets.EMPTY);
        styleDialogPane(dialog.getDialogPane(), true);
        dialog.setOnShowing(e -> styleDialogPane(dialog.getDialogPane(), true));
        return dialog.showAndWait().filter(bt -> bt == ButtonType.OK).isPresent();
    }

    private HBox buildCustomDialogHeader(String titleText, Dialog<?> dialog) {
        Theme t = currentTheme;
        Label titleLbl = new Label(titleText);
        titleLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + t.accent + ";");

        Label closeX = new Label("\u2715");
        closeX.setCursor(Cursor.HAND);
        closeX.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: " + t.textMuted
                + "; -fx-padding: 2 6 2 6;");
        closeX.setOnMouseClicked(e -> {
            dialog.setResult(null);
            dialog.close();
        });

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox bar = new HBox(10, titleLbl, sp, closeX);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(12, 16, 12, 18));
        bar.setStyle("-fx-background-color: " + t.topBar
                + "; -fx-border-color: " + t.border + "; -fx-border-width: 0 0 1 0;");

        final double[] drag = new double[2];
        bar.setOnMousePressed(e -> {
            Stage st = (Stage) dialog.getDialogPane().getScene().getWindow();
            drag[0] = st.getX() - e.getScreenX();
            drag[1] = st.getY() - e.getScreenY();
        });
        bar.setOnMouseDragged(e -> {
            Stage st = (Stage) dialog.getDialogPane().getScene().getWindow();
            st.setX(e.getScreenX() + drag[0]);
            st.setY(e.getScreenY() + drag[1]);
        });
        return bar;
    }

    private void styleDialogPane(javafx.scene.control.DialogPane pane, boolean dangerOk) {
        Theme t = currentTheme;
        var css = AdminPanel.class.getResource("/airline/ui/resources/style.css");
        if (css != null && !pane.getStylesheets().contains(css.toExternalForm())) {
            pane.getStylesheets().add(css.toExternalForm());
        }
        pane.setStyle(t.rootCssVariables()
                + " -fx-background-color: " + t.bg + ";"
                + " -fx-border-color: " + t.accent + ";"
                + " -fx-border-width: 1.5;");

        javafx.scene.Node buttonBar = pane.lookup(".button-bar");
        if (buttonBar != null) {
            buttonBar.setStyle("-fx-background-color: " + t.bg + "; -fx-padding: 8 18 14 18;");
        }

        String primaryStyle = dangerOk
                ? "-fx-background-color: #B91C1C; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; "
                        + "-fx-background-radius: 7; -fx-padding: 7 16 7 16; -fx-cursor: hand;"
                : "-fx-background-color: " + t.accent + "; -fx-text-fill: " + t.accentText
                        + "; -fx-font-weight: bold; -fx-background-radius: 7; -fx-padding: 7 16 7 16; -fx-cursor: hand;";
        String secondaryStyle = "-fx-background-color: " + t.surfaceAlt + "; -fx-text-fill: " + t.textPrimary
                + "; -fx-border-color: " + t.border + "; -fx-border-radius: 7; -fx-font-weight: bold; "
                + "-fx-background-radius: 7; -fx-padding: 7 14 7 14; -fx-cursor: hand;";

        for (ButtonType bt : pane.getButtonTypes()) {
            javafx.scene.Node btn = pane.lookupButton(bt);
            if (btn instanceof Button b) {
                boolean isOk = bt.getButtonData() == ButtonBar.ButtonData.OK_DONE
                        || bt == ButtonType.OK;
                b.setStyle(isOk ? primaryStyle : secondaryStyle);
            }
        }
    }

    private Label dialogLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: " + currentTheme.textPrimary + ";");
        return l;
    }

    private String dialogFieldStyle() {
        return "-fx-background-color: " + currentTheme.surfaceAlt + "; -fx-text-fill: " + currentTheme.textPrimary
                + "; -fx-prompt-text-fill: " + currentTheme.textMuted + "; -fx-border-color: " + currentTheme.border
                + "; -fx-border-radius: 7; -fx-background-radius: 7; -fx-padding: 6 10 6 10; -fx-font-size: 12px;";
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
