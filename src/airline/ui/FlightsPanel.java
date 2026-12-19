package airline.ui;

import airline.ReservationSystem;
import airline.booking.Seat;
import airline.exceptions.AirlineException;
import airline.flights.Flight;
import airline.users.Passenger;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

// Search flights, pick one, pick a seat. Searching and sorting go through FlightSearchPanel.
// onBook is called with the chosen flight and seat.
public class FlightsPanel extends VBox {

    private static final String FIELD = "-fx-background-color: #13233A; -fx-text-fill: #F8FAFC; "
            + "-fx-prompt-text-fill: #7C8CA3; -fx-background-radius: 7; -fx-border-color: #1E324B; -fx-border-radius: 7;";
    private static final String GOLD_BTN = "-fx-background-color: #D4AF37; -fx-text-fill: #0F2347; "
            + "-fx-font-weight: bold; -fx-background-radius: 7; -fx-padding: 8 16 8 16;";

    private final ReservationSystem rs;
    private final FlightSearchPanel search;
    private final BiConsumer<Flight, Seat> onBook;
    private final TableView<Flight> table = new TableView<>();
    private final TextField origin = new TextField();
    private final TextField destination = new TextField();
    private final DatePicker date = new DatePicker();
    private final ComboBox<String> sort = new ComboBox<>(
            FXCollections.observableArrayList("departure", "price", "duration", "destination"));
    private Passenger passenger;

    public FlightsPanel(ReservationSystem rs, BiConsumer<Flight, Seat> onBook) {
        this.rs = rs;
        this.onBook = onBook;
        this.search = new FlightSearchPanel(rs.getFlightManager());

        setSpacing(12);
        setPadding(new Insets(24, 28, 24, 28));
        setStyle("-fx-background-color: #0B1626;");

        Label title = new Label("Find a Flight");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #F8FAFC;");

        origin.setPromptText("From (city or code)");
        destination.setPromptText("To (city or code)");
        date.setPromptText("Any date");
        sort.setValue("departure");
        for (Control c : List.of(origin, destination, date, sort)) c.setStyle(FIELD);

        Button searchBtn = new Button("Search");
        searchBtn.setStyle(GOLD_BTN);
        searchBtn.setDefaultButton(true);
        searchBtn.setOnAction(e -> refresh());
        Button bookBtn = new Button("Choose Seat & Book");
        bookBtn.setStyle(GOLD_BTN);
        bookBtn.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        bookBtn.setOnAction(e -> chooseSeat());

        HBox filters = new HBox(10, origin, destination, date, sort, searchBtn);
        filters.setAlignment(Pos.CENTER_LEFT);

        buildTable();
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setRowFactory(tv -> {
            TableRow<Flight> row = new TableRow<>();
            row.setOnMouseClicked(ev -> { if (ev.getClickCount() == 2 && !row.isEmpty()) chooseSeat(); });
            return row;
        });

        getChildren().addAll(title, filters, table, bookBtn);
    }

    public void setPassenger(Passenger p) { this.passenger = p; }

    // Runs the search again with the current filters.
    public void refresh() {
        table.getItems().setAll(search.searchFlights(
                origin.getText(), destination.getText(), date.getValue(), sort.getValue()));
    }

    private void buildTable() {
        table.setStyle("-fx-background-color: #13233A; -fx-control-inner-background: #13233A; "
                + "-fx-text-fill: #F8FAFC; -fx-table-cell-border-color: #1E324B;");
        table.setPlaceholder(new Label("No flights match your search."));
        table.getColumns().addAll(
                col("Flight", 90, f -> f.getFlightId()),
                col("Route", 130, f -> f.getOrigin() + " \u2192 " + f.getDestination()),
                col("Departs", 150, f -> f.getDepartureTime().toString().replace('T', ' ')),
                col("Arrives", 150, f -> f.getArrivalTime().toString().replace('T', ' ')),
                col("Type", 110, Flight::getFlightType),
                col("Airline", 150, f -> f.getAirline().getName()),
                col("From price", 100, f -> String.format(Locale.US, "$%.2f", f.calculatePrice())));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private TableColumn<Flight, String> col(String name, double w, java.util.function.Function<Flight, String> f) {
        TableColumn<Flight, String> c = new TableColumn<>(name);
        c.setPrefWidth(w);
        c.setCellValueFactory(cd -> new javafx.beans.property.SimpleStringProperty(f.apply(cd.getValue())));
        return c;
    }

    private void chooseSeat() {
        Flight flight = table.getSelectionModel().getSelectedItem();
        if (flight == null) return;
        if (passenger == null) {
            new Alert(Alert.AlertType.INFORMATION, "Sign in as a passenger to book a seat.").showAndWait();
            return;
        }
        UiErrors.run(() -> {
            List<Seat> free = rs.getBookingManager().getSeatMap(flight.getFlightId()).getAvailableSeats();
            if (free.isEmpty()) throw new AirlineException("Flight " + flight.getFlightId() + " is fully booked.");
            ListView<Seat> list = new ListView<>(FXCollections.observableArrayList(free));
            list.setCellFactory(lv -> new ListCell<>() {
                @Override protected void updateItem(Seat s, boolean empty) {
                    super.updateItem(s, empty);
                    setText(empty || s == null ? null : String.format(Locale.US, "%-5s %-9s $%.2f",
                            s.getSeatNumber(), s.getSeatClass(),
                            rs.getPaymentManager().getPricingService().calculateFinalPrice(flight, s, passenger)));
                    setStyle("-fx-font-family: 'Consolas', monospace;");
                }
            });
            Dialog<Seat> dlg = new Dialog<>();
            dlg.setTitle("Choose a seat");
            dlg.setHeaderText(flight.getFlightId() + "  " + flight.getOrigin() + " \u2192 " + flight.getDestination()
                    + "  (" + free.size() + " seats free, prices include fees and your discount)");
            dlg.getDialogPane().setContent(list);
            dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            dlg.getDialogPane().lookupButton(ButtonType.OK).disableProperty()
                    .bind(list.getSelectionModel().selectedItemProperty().isNull());
            dlg.setResultConverter(bt -> bt == ButtonType.OK ? list.getSelectionModel().getSelectedItem() : null);
            dlg.showAndWait().ifPresent(seat -> onBook.accept(flight, seat));
        });
    }
}
