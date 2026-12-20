package airline.ui;

import airline.ReservationSystem;
import airline.booking.SeatMap;
import airline.exceptions.AirlineException;
import airline.exceptions.InvalidInputException;
import airline.flights.Flight;
import airline.flights.FlightComparators;
import airline.users.Passenger;
import airline.util.SortUtils;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

// searches and sorts flights using module 1 managers directly in javafx and hands the chosen flight to BookingPanel
public class FlightsPanel extends VBox {

    private static final String FIELD = "-fx-background-color: #13233A; -fx-text-fill: #F8FAFC; "
            + "-fx-prompt-text-fill: #7C8CA3; -fx-background-radius: 7; -fx-border-color: #1E324B; -fx-border-radius: 7;";
    private static final String GOLD_BTN = "-fx-background-color: #D4AF37; -fx-text-fill: #0F2347; "
            + "-fx-font-weight: bold; -fx-background-radius: 7; -fx-padding: 8 16 8 16;";
    private static final String MUTED_BTN = "-fx-background-color: #13233A; -fx-text-fill: #CBD5E1; "
            + "-fx-font-weight: bold; -fx-background-radius: 7; -fx-border-color: #1E324B; "
            + "-fx-border-radius: 7; -fx-padding: 8 14 8 14;";

    private final ReservationSystem rs;
    private final Consumer<Flight> onSelectFlight;
    private final Label title = new Label("Find a Flight");
    private final TableView<Flight> table = new TableView<>();
    private final TextField origin = new TextField();
    private final TextField destination = new TextField();
    private final DatePicker date = new DatePicker();
    private final ComboBox<String> sort = new ComboBox<>(
            FXCollections.observableArrayList("departure", "price", "duration", "destination"));
    private final Button searchBtn = new Button("Search");
    private final Button clearBtn = new Button("Clear");
    private final Button bookBtn = new Button("Choose Seat & Book");
    private Passenger passenger;

    public FlightsPanel(ReservationSystem rs, Consumer<Flight> onSelectFlight) {
        this.rs = rs;
        this.onSelectFlight = onSelectFlight;

        setSpacing(12);
        setPadding(new Insets(24, 28, 24, 28));
        setStyle("-fx-background-color: #0B1626;");

        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #F8FAFC;");

        origin.setPromptText("From (city or code)");
        destination.setPromptText("To (city or code)");
        date.setPromptText("Any date");
        sort.setValue("departure");
        for (Control c : List.of(origin, destination, date, sort)) c.setStyle(FIELD);
        origin.setOnAction(e -> refresh());
        destination.setOnAction(e -> refresh());
        sort.setOnAction(e -> refresh());

        searchBtn.setStyle(GOLD_BTN);
        searchBtn.setDefaultButton(true);
        searchBtn.setOnAction(e -> refresh());

        clearBtn.setStyle(MUTED_BTN);
        clearBtn.setOnAction(e -> {
            origin.clear();
            destination.clear();
            date.setValue(null);
            sort.setValue("departure");
            refresh();
        });

        bookBtn.setStyle(GOLD_BTN);
        bookBtn.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        bookBtn.setOnAction(e -> openSeatMap());

        HBox filters = new HBox(10, origin, destination, date, sort, searchBtn, clearBtn);
        filters.setAlignment(Pos.CENTER_LEFT);

        buildTable();
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setRowFactory(tv -> {
            TableRow<Flight> row = new TableRow<>();
            row.setOnMouseClicked(ev -> { if (ev.getClickCount() == 2 && !row.isEmpty()) openSeatMap(); });
            return row;
        });

        getChildren().addAll(title, filters, table, bookBtn);
    }

    public void setPassenger(Passenger p) { this.passenger = p; }

    public void applyTheme(Theme theme) {
        if (theme == null) return;
        setStyle("-fx-background-color: " + theme.bg + ";");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: " + theme.textPrimary + ";");
        String fieldStyle = "-fx-background-color: " + theme.surfaceAlt + "; -fx-text-fill: " + theme.textPrimary
                + "; -fx-prompt-text-fill: " + theme.textMuted + "; -fx-background-radius: 7; "
                + "-fx-border-color: " + theme.border + "; -fx-border-radius: 7;";
        for (Control c : List.of(origin, destination, date, sort)) c.setStyle(fieldStyle);
        String accentBtn = "-fx-background-color: " + theme.accent + "; -fx-text-fill: " + theme.accentText
                + "; -fx-font-weight: bold; -fx-background-radius: 7; -fx-padding: 8 16 8 16;";
        String mutedBtn = "-fx-background-color: " + theme.surfaceAlt + "; -fx-text-fill: " + theme.textPrimary
                + "; -fx-font-weight: bold; -fx-background-radius: 7; -fx-border-color: " + theme.border
                + "; -fx-border-radius: 7; -fx-padding: 8 14 8 14;";
        searchBtn.setStyle(accentBtn);
        bookBtn.setStyle(accentBtn);
        clearBtn.setStyle(mutedBtn);
        table.setStyle("-fx-background-color: " + theme.surfaceAlt + "; -fx-control-inner-background: "
                + theme.surfaceAlt + "; -fx-text-fill: " + theme.textPrimary
                + "; -fx-table-cell-border-color: " + theme.border + ";");
    }

    // queries FlightManager and sorts with module 1 SortUtils and FlightComparators without touching swing
    public void refresh() {
        List<Flight> results = rs.getFlightManager().search(
                origin.getText(), destination.getText(), date.getValue());
        LocalDateTime now = LocalDateTime.now();
        results.removeIf(f -> !f.getDepartureTime().isAfter(now));
        SortUtils.sort(results, comparatorFor(sort.getValue()));
        table.getItems().setAll(results);
    }

    private static Comparator<Flight> comparatorFor(String sortOption) {
        if (sortOption == null) {
            return FlightComparators.byDeparture();
        }
        return switch (sortOption.trim().toLowerCase(Locale.ROOT)) {
            case "price" -> FlightComparators.byPrice();
            case "duration" -> FlightComparators.byDuration();
            case "destination" -> FlightComparators.byDestination();
            default -> FlightComparators.byDeparture();
        };
    }

    private void buildTable() {
        table.setStyle("-fx-background-color: #13233A; -fx-control-inner-background: #13233A; "
                + "-fx-text-fill: #F8FAFC; -fx-table-cell-border-color: #1E324B;");
        table.setPlaceholder(new Label("No flights match your search."));
        table.getColumns().addAll(
                col("Flight", 85, f -> f.getFlightId()),
                col("Route", 120, f -> f.getOrigin() + " \u2192 " + f.getDestination()),
                col("Departs", 145, f -> f.getDepartureTime().toString().replace('T', ' ')),
                col("Arrives", 145, f -> f.getArrivalTime().toString().replace('T', ' ')),
                col("Type", 105, Flight::getFlightType),
                col("Airline", 140, f -> f.getAirline().getName()),
                col("Seats", 85, this::seatAvailabilityText),
                col("From price", 95, f -> String.format(Locale.US, "$%.2f", f.calculatePrice())));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private String seatAvailabilityText(Flight f) {
        try {
            SeatMap map = rs.getBookingManager().getSeatMap(f.getFlightId());
            return map.getAvailableCount() + " / " + map.getTotalCount();
        } catch (AirlineException e) {
            return "-";
        }
    }

    private TableColumn<Flight, String> col(String name, double w, java.util.function.Function<Flight, String> f) {
        TableColumn<Flight, String> c = new TableColumn<>(name);
        c.setPrefWidth(w);
        c.setCellValueFactory(cd -> new javafx.beans.property.SimpleStringProperty(f.apply(cd.getValue())));
        return c;
    }

    private void openSeatMap() {
        Flight flight = table.getSelectionModel().getSelectedItem();
        if (flight == null) return;
        if (passenger == null) {
            new Alert(Alert.AlertType.INFORMATION, "Sign in as a passenger to book a seat.").showAndWait();
            return;
        }
        UiErrors.run(() -> {
            if (!flight.getDepartureTime().isAfter(LocalDateTime.now())) {
                throw new InvalidInputException(
                        "Cannot book flight " + flight.getFlightId() + ": the flight has already departed.");
            }
            SeatMap map = rs.getBookingManager().getSeatMap(flight.getFlightId());
            if (map.getAvailableCount() <= 0) {
                throw new AirlineException("Flight " + flight.getFlightId() + " is fully booked.");
            }
            if (onSelectFlight != null) {
                onSelectFlight.accept(flight);
            }
        });
    }
}
