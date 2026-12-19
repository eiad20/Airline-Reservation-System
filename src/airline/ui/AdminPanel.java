package airline.ui;

import airline.ReservationSystem;
import airline.booking.Booking;
import airline.booking.BookingStatus;
import airline.flights.Flight;
import airline.payment.Payment;
import airline.payment.PaymentStatus;
import airline.users.Person;
import java.util.Locale;
import java.util.function.Function;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

// Admin screen: totals, radar, and tables to remove flights/users or cancel bookings.
public class AdminPanel extends VBox {

    private static final String CARD = "-fx-background-color: #13233A; -fx-background-radius: 12; "
            + "-fx-border-color: #1E324B; -fx-border-radius: 12;";
    private static final String DANGER = "-fx-background-color: #991B1B; -fx-text-fill: white; "
            + "-fx-font-weight: bold; -fx-background-radius: 7; -fx-padding: 7 14 7 14;";

    private final ReservationSystem rs;
    private final Label flightsStat = stat(), usersStat = stat(), bookingsStat = stat(), revenueStat = stat();
    private final RadarView radar = new RadarView();
    private final TableView<Flight> flightTable = new TableView<>();
    private final TableView<Person> userTable = new TableView<>();
    private final TableView<Booking> bookingTable = new TableView<>();
    private Runnable onDataChanged;

    public AdminPanel(ReservationSystem rs) {
        this.rs = rs;
        setSpacing(14);
        setPadding(new Insets(24, 28, 24, 28));
        setStyle("-fx-background-color: #0B1626;");

        Label title = new Label("Admin Dashboard");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #F8FAFC;");
        Button refresh = new Button("Refresh");
        refresh.setStyle("-fx-background-color: #D4AF37; -fx-text-fill: #0F2347; -fx-font-weight: bold; "
                + "-fx-background-radius: 7; -fx-padding: 7 14 7 14;");
        refresh.setOnAction(e -> refresh());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(10, title, spacer, refresh);
        header.setAlignment(Pos.CENTER_LEFT);

        HBox stats = new HBox(12, card("Flights", flightsStat), card("Users", usersStat),
                card("Confirmed bookings", bookingsStat), card("Revenue", revenueStat));
        radar.setPrefSize(190, 190);
        radar.setMinSize(190, 190);
        radar.setMaxSize(190, 190);
        HBox top = new HBox(16, stats, radar);
        top.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(stats, Priority.ALWAYS);

        TabPane tabs = new TabPane(
                tab("Flights", flightTable, "Remove selected flight", this::removeFlight),
                tab("Users", userTable, "Remove selected passenger", this::removeUser),
                tab("Bookings", bookingTable, "Cancel selected booking", this::cancelBooking));
        VBox.setVgrow(tabs, Priority.ALWAYS);

        flightTable.getColumns().addAll(
                col("Flight", 90, (Flight f) -> f.getFlightId()),
                col("Route", 140, f -> f.getOrigin() + " \u2192 " + f.getDestination()),
                col("Type", 110, Flight::getFlightType),
                col("Departs", 150, f -> f.getDepartureTime().toString().replace('T', ' ')),
                col("Aircraft", 150, f -> f.getAircraft().getModel()),
                col("Price", 90, f -> String.format(Locale.US, "$%.2f", f.calculatePrice())));
        userTable.getColumns().addAll(
                col("ID", 90, (Person p) -> p.getId()), col("Name", 170, Person::getName),
                col("Email", 200, Person::getEmail), col("Role", 100, Person::getRole));
        bookingTable.getColumns().addAll(
                col("Booking", 90, (Booking b) -> b.getBookingId()),
                col("Passenger", 160, b -> b.getPassenger().getName()),
                col("Flight", 90, b -> b.getFlight().getFlightId()),
                col("Seat", 70, b -> b.getSeat().getSeatNumber()),
                col("Status", 110, b -> b.getStatus().name()));
        for (TableView<?> t : java.util.List.of(flightTable, userTable, bookingTable)) {
            t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        }

        getChildren().addAll(header, top, tabs);
        refresh();
    }

    // Reloads the totals and tables.
    public void refresh() {
        var flights = rs.getFlightManager().getAllFlights();
        var users = rs.getUserManager().getAllUsers();
        var bookings = rs.getBookingManager().getAllBookings();
        double revenue = 0;
        for (Payment p : rs.getPaymentManager().getAllPayments()) {
            if (p.getStatus() == PaymentStatus.COMPLETED) revenue += p.getAmount();
        }
        long confirmed = bookings.stream().filter(b -> b.getStatus() == BookingStatus.CONFIRMED).count();
        flightsStat.setText(String.valueOf(flights.size()));
        usersStat.setText(String.valueOf(users.size()));
        bookingsStat.setText(String.valueOf(confirmed));
        revenueStat.setText(String.format(Locale.US, "$%,.2f", revenue));

        flightTable.getItems().setAll(flights);
        userTable.getItems().setAll(users);
        bookingTable.getItems().setAll(bookings);

        radar.clearBlips();
        for (Flight f : flights) {   // one blip per flight, placed deterministically from its id
            int h = f.getFlightId().hashCode();
            radar.addBlip(Math.abs(h % 360), 0.2 + (Math.abs(h / 7) % 70) / 100.0);
        }
    }

    public void stopAnimation() { radar.stop(); }

    // notifies MainFrame when admin removes a flight or user or cancels a booking so csv stays in sync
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
        if (!(p instanceof airline.users.Passenger)) {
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

    private static boolean confirm(String msg) {
        return new Alert(Alert.AlertType.CONFIRMATION, msg).showAndWait().filter(bt -> bt == ButtonType.OK).isPresent();
    }

    private static Tab tab(String name, TableView<?> table, String actionText, Runnable action) {
        Button b = new Button(actionText);
        b.setStyle(DANGER);
        b.setOnAction(e -> action.run());
        VBox box = new VBox(10, table, b);
        box.setPadding(new Insets(10));
        VBox.setVgrow(table, Priority.ALWAYS);
        Tab t = new Tab(name, box);
        t.setClosable(false);
        return t;
    }

    private static <T> TableColumn<T, String> col(String name, double w, Function<T, String> f) {
        TableColumn<T, String> c = new TableColumn<>(name);
        c.setPrefWidth(w);
        c.setCellValueFactory(cd -> new SimpleStringProperty(f.apply(cd.getValue())));
        return c;
    }

    private static Label stat() {
        Label l = new Label("0");
        l.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");
        return l;
    }

    private static VBox card(String caption, Label value) {
        Label c = new Label(caption);
        c.setStyle("-fx-font-size: 12px; -fx-text-fill: #CBD5E1;");
        VBox box = new VBox(4, value, c);
        box.setPadding(new Insets(14, 18, 14, 18));
        box.setStyle(CARD);
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }
}
