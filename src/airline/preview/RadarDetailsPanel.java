package airline.preview;

import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.Flight;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/**
 * Floating detail card displaying read-only schedule, aircraft, and pricing details for a flight.
 */
public class RadarDetailsPanel extends VBox {

    private static final double PANEL_WIDTH = 260.0;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ROOT);
    private static final Color SHADOW_COLOR = Color.rgb(15, 23, 42, 0.22);

    private static final String CARD_STYLE =
            "-fx-background-color: #FFFFFF; -fx-background-radius: 12; "
                    + "-fx-border-color: #E2E8F0; -fx-border-radius: 12; -fx-border-width: 1;";
    private static final String TITLE_STYLE = "-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0F172A;";
    private static final String BADGE_STYLE =
            "-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #1E3A8A; "
                    + "-fx-background-color: #DBEAFE; -fx-background-radius: 6; -fx-padding: 2 8 2 8;";
    private static final String ROUTE_STYLE = "-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1E293B;";
    private static final String KEY_STYLE = "-fx-font-size: 11px; -fx-text-fill: #64748B;";
    private static final String VAL_STYLE = "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0F172A;";
    private static final String CLOSE_STYLE = "-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #64748B;";

    private final Label flightIdLabel = new Label("-");
    private final Label flightTypeLabel = new Label("-");
    private final Label routeLabel = new Label("-");
    private final Label airlineLabel = new Label("-");
    private final Label aircraftLabel = new Label("-");
    private final Label departureLabel = new Label("-");
    private final Label arrivalLabel = new Label("-");
    private final Label durationLabel = new Label("-");
    private final Label basePriceLabel = new Label("-");
    private final Label finalPriceLabel = new Label("-");

    /**
     * Constructs a hidden flight details card ready to be shown when a plane marker is clicked.
     */
    public RadarDetailsPanel() {
        setPrefWidth(PANEL_WIDTH);
        setMaxWidth(PANEL_WIDTH);
        setMaxHeight(Region.USE_PREF_SIZE);
        setPadding(new Insets(14));
        setSpacing(8);
        setStyle(CARD_STYLE);
        setEffect(new DropShadow(16.0, 0.0, 6.0, SHADOW_COLOR));

        flightIdLabel.setStyle(TITLE_STYLE);
        flightTypeLabel.setStyle(BADGE_STYLE);
        routeLabel.setStyle(ROUTE_STYLE);
        routeLabel.setWrapText(true);

        Label closeLabel = new Label("✕");
        closeLabel.setStyle(CLOSE_STYLE);
        closeLabel.setCursor(Cursor.HAND);
        closeLabel.setOnMouseClicked(e -> {
            e.consume();
            hide();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(8, flightIdLabel, flightTypeLabel, spacer, closeLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        Region divider = new Region();
        divider.setPrefHeight(1);
        divider.setStyle("-fx-background-color: #E2E8F0;");

        getChildren().addAll(
                header,
                routeLabel,
                divider,
                row("Airline", airlineLabel),
                row("Aircraft", aircraftLabel),
                row("Departure", departureLabel),
                row("Arrival", arrivalLabel),
                row("Duration", durationLabel),
                row("Base Price", basePriceLabel),
                row("Flight Price", finalPriceLabel)
        );

        addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);
        hide();
    }

    /**
     * Populates and reveals the panel with details from the given flight.
     */
    public void show(Flight flight) {
        if (flight == null) {
            hide();
            return;
        }
        flightIdLabel.setText(safe(flight.getFlightId()));
        flightTypeLabel.setText(safe(flight.getFlightType()));
        routeLabel.setText(safe(flight.getOrigin()) + " → " + safe(flight.getDestination()));

        Airline airline = flight.getAirline();
        airlineLabel.setText(airline == null ? "-" : safe(airline.getName()));

        Aircraft aircraft = flight.getAircraft();
        if (aircraft == null) {
            aircraftLabel.setText("-");
        } else {
            aircraftLabel.setText(safe(aircraft.getModel()) + " (" + aircraft.getSeatCapacity() + " seats)");
        }

        LocalDateTime dep = flight.getDepartureTime();
        LocalDateTime arr = flight.getArrivalTime();
        departureLabel.setText(dep == null ? "-" : dep.format(TIME_FMT));
        arrivalLabel.setText(arr == null ? "-" : arr.format(TIME_FMT));
        durationLabel.setText(formatDuration(dep, arr));

        basePriceLabel.setText(formatMoney(flight.getBasePrice()));
        finalPriceLabel.setText(formatMoney(flight.calculatePrice()));

        setVisible(true);
        setManaged(true);
    }

    /**
     * Hides the flight details panel.
     */
    public void hide() {
        setVisible(false);
        setManaged(false);
    }

    private HBox row(String key, Label valueLabel) {
        Label keyLabel = new Label(key);
        keyLabel.setStyle(KEY_STYLE);
        valueLabel.setStyle(VAL_STYLE);
        valueLabel.setWrapText(true);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox line = new HBox(8, keyLabel, spacer, valueLabel);
        line.setAlignment(Pos.CENTER_LEFT);
        return line;
    }

    private static String safe(String text) {
        return (text == null || text.isBlank()) ? "-" : text.trim();
    }

    private static String formatDuration(LocalDateTime dep, LocalDateTime arr) {
        if (dep == null || arr == null || !arr.isAfter(dep)) {
            return "-";
        }
        long totalMinutes = Duration.between(dep, arr).toMinutes();
        long hours = totalMinutes / 60;
        long minutes = totalMinutes % 60;
        return hours + "h " + minutes + "m";
    }

    private static String formatMoney(double amount) {
        double rounded = Math.round(amount * 100.0) / 100.0;
        return String.format(Locale.ROOT, "$%.2f", rounded);
    }
}
