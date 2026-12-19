package airline.preview;

import airline.flights.Flight;
import airline.flights.FlightManager;
import java.net.URL;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/**
 * Flightradar24-style live world map plotting flights, route trails, airport pins, and status HUD.
 */
public class RadarView extends StackPane {

    private static final String MAP_RESOURCE = "/airline/preview/resources/worldmap.png";
    private static final double FRAME_MILLIS = 1000.0 / 60.0;
    private static final double INACTIVE_OPACITY = 0.35;
    private static final double ACTIVE_OPACITY = 1.0;
    private static final double DETAILS_MARGIN = 16.0;
    private static final double HUD_MARGIN = 16.0;

    private static final Color FALLBACK_BG = Color.web("#0B1626");
    private static final Color GRATICULE_MINOR = Color.web("#1E324B");
    private static final Color GRATICULE_MAJOR = Color.web("#385272");
    private static final Color AIRPORT_PIN_IDLE = Color.rgb(203, 213, 225, 0.72);
    private static final Color AIRPORT_PIN_ACTIVE = Color.web("#FFFFFF");
    private static final Color AIRPORT_LABEL_COLOR = Color.rgb(226, 232, 240, 0.82);
    private static final Font AIRPORT_FONT = Font.font("Consolas", FontWeight.BOLD, 9.5);

    private static final String HUD_STYLE =
            "-fx-background-color: rgba(11, 22, 38, 0.86); -fx-background-radius: 10; "
                    + "-fx-border-color: rgba(148, 163, 184, 0.30); -fx-border-radius: 10; "
                    + "-fx-border-width: 1; -fx-padding: 8 12 8 12;";
    private static final String HUD_COUNT_STYLE =
            "-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #F8FAFC;";
    private static final String HUD_LEGEND_STYLE =
            "-fx-font-size: 10.5px; -fx-text-fill: #CBD5E1;";
    private static final String FILTER_PILL_IDLE =
            "-fx-background-color: rgba(30, 41, 59, 0.85); -fx-text-fill: #CBD5E1; "
                    + "-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 3 8 3 8;";
    private static final String FILTER_PILL_ACTIVE =
            "-fx-background-color: #FACC15; -fx-text-fill: #0B1626; "
                    + "-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 3 8 3 8;";

    private final FlightManager flightManager;
    private final Pane mapLayer = new Pane();
    private final Canvas routeCanvas = new Canvas();
    private final Pane markerLayer = new Pane();
    private final Rectangle markerClip = new Rectangle();
    private final RadarDetailsPanel detailsPanel = new RadarDetailsPanel();
    private final Label hudCountLabel = new Label("Live Radar");
    private final TextField searchField = new TextField();
    private final Map<String, Label> filterPills = new LinkedHashMap<>();
    private final List<TrackedFlight> trackedFlights = new ArrayList<>();
    private final List<String> unresolvedFlightIds = new ArrayList<>();
    private final Map<String, Airport> activeAirports = new LinkedHashMap<>();
    private final Timeline timeline;
    private final EventHandler<KeyEvent> escHandler;

    private Canvas fallbackCanvas;
    private boolean usingFallbackMap;
    private Flight selectedFlight;
    private Flight hoveredFlight;
    private String activeFilterMode = "ALL";
    private int lastInAirCount = -1;
    private int lastInactiveCount = -1;
    private double pulsePhase = 0.0;

    private static final class TrackedFlight {
        final Flight flight;
        final Airport origin;
        final Airport destination;
        final PlaneMarker marker;
        double currentLat;
        double currentLon;
        boolean inFlight;

        TrackedFlight(Flight flight, Airport origin, Airport destination, PlaneMarker marker) {
            this.flight = flight;
            this.origin = origin;
            this.destination = destination;
            this.marker = marker;
        }
    }

    /**
     * Creates an animated radar map backed by the supplied {@link FlightManager}.
     */
    public RadarView(FlightManager flightManager) {
        this.flightManager = Objects.requireNonNull(flightManager, "FlightManager cannot be null.");

        setStyle("-fx-background-color: #08111E;");
        setAlignment(Pos.CENTER);

        initMapLayer();

        routeCanvas.setMouseTransparent(true);

        markerLayer.setPickOnBounds(false);
        markerLayer.setClip(markerClip);

        VBox hudCard = buildStatusHud();
        StackPane.setAlignment(hudCard, Pos.BOTTOM_LEFT);
        StackPane.setMargin(hudCard, new Insets(HUD_MARGIN));

        HBox filterBar = buildFilterBar();
        StackPane.setAlignment(filterBar, Pos.TOP_LEFT);
        StackPane.setMargin(filterBar, new Insets(HUD_MARGIN));

        StackPane.setAlignment(detailsPanel, Pos.CENTER_RIGHT);
        StackPane.setMargin(detailsPanel, new Insets(DETAILS_MARGIN));

        getChildren().addAll(mapLayer, routeCanvas, markerLayer, filterBar, hudCard, detailsPanel);

        setOnMouseClicked(e -> clearSelection());

        escHandler = event -> {
            if (event.getCode() == KeyCode.ESCAPE && (detailsPanel.isVisible() || selectedFlight != null)) {
                clearSelection();
                event.consume();
            }
        };
        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (oldScene != null) {
                oldScene.removeEventFilter(KeyEvent.KEY_PRESSED, escHandler);
            }
            if (newScene != null) {
                newScene.addEventFilter(KeyEvent.KEY_PRESSED, escHandler);
            }
        });

        widthProperty().addListener((obs, oldVal, newVal) -> updateMapBounds());
        heightProperty().addListener((obs, oldVal, newVal) -> updateMapBounds());

        refreshFlights();

        timeline = new Timeline(new KeyFrame(javafx.util.Duration.millis(FRAME_MILLIS), e -> tick()));
        timeline.setCycleCount(Animation.INDEFINITE);
        timeline.play();
    }

    /**
     * Projects a longitude in degrees (-180..180) onto a pixel X coordinate for the given map width.
     */
    public static double xFor(double longitude, double width) {
        return (longitude + 180.0) / 360.0 * width;
    }

    /**
     * Projects a latitude in degrees (-90..90) onto a pixel Y coordinate for the given map height.
     */
    public static double yFor(double latitude, double height) {
        return (90.0 - latitude) / 180.0 * height;
    }

    /**
     * Re-reads flights from {@link FlightManager} and rebuilds all aircraft markers.
     */
    public void refreshFlights() {
        trackedFlights.clear();
        unresolvedFlightIds.clear();
        activeAirports.clear();
        markerLayer.getChildren().clear();
        selectedFlight = null;
        hoveredFlight = null;
        detailsPanel.hide();

        List<Flight> flights = flightManager.getAllFlights();
        if (flights == null) {
            return;
        }

        for (Flight flight : flights) {
            if (flight == null) {
                continue;
            }
            Airport origin = AirportTable.resolve(flight.getOrigin());
            if (origin == null) {
                unresolvedFlightIds.add(flight.getFlightId());
                System.out.println("Radar: no airport for flight " + flight.getFlightId()
                        + " (origin \"" + flight.getOrigin() + "\")");
                continue;
            }
            Airport dest = AirportTable.resolve(flight.getDestination());
            if (dest == null) {
                unresolvedFlightIds.add(flight.getFlightId());
                System.out.println("Radar: no airport for flight " + flight.getFlightId()
                        + " (destination \"" + flight.getDestination() + "\")");
                continue;
            }

            activeAirports.putIfAbsent(origin.getCode(), origin);
            activeAirports.putIfAbsent(dest.getCode(), dest);

            PlaneMarker marker = new PlaneMarker(flight, 0.0, 0.0);
            marker.setOnPlaneClick(this::selectFlight);
            marker.setOnPlaneHover(f -> hoveredFlight = f);
            markerLayer.getChildren().add(marker);
            trackedFlights.add(new TrackedFlight(flight, origin, dest, marker));
        }

        tick();
    }

    /**
     * Stops the animation timeline cleanly; safe to call multiple times.
     */
    public void stopAnimation() {
        timeline.stop();
    }

    /**
     * Returns an immutable list of flight IDs whose origin or destination could not be resolved.
     */
    public List<String> getUnresolvedFlightIds() {
        return Collections.unmodifiableList(new ArrayList<>(unresolvedFlightIds));
    }

    private void selectFlight(Flight flight) {
        selectedFlight = flight;
        for (TrackedFlight tf : trackedFlights) {
            tf.marker.setSelected(tf.flight.equals(flight));
        }
        detailsPanel.show(flight);
    }

    private void clearSelection() {
        selectedFlight = null;
        for (TrackedFlight tf : trackedFlights) {
            tf.marker.setSelected(false);
        }
        detailsPanel.hide();
    }

    private VBox buildStatusHud() {
        hudCountLabel.setStyle(HUD_COUNT_STYLE);

        HBox legend = new HBox(
                12.0,
                legendItem("International", PlaneMarker.colorForType("INTERNATIONAL")),
                legendItem("Domestic", PlaneMarker.colorForType("DOMESTIC")),
                legendItem("Charter", PlaneMarker.colorForType("CHARTER"))
        );
        legend.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(5.0, hudCountLabel, legend);
        box.setStyle(HUD_STYLE);
        box.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        box.setMouseTransparent(true);
        return box;
    }

    private static HBox legendItem(String text, Color color) {
        Circle dot = new Circle(4.0, color);
        Label label = new Label(text);
        label.setStyle(HUD_LEGEND_STYLE);
        HBox item = new HBox(5.0, dot, label);
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }

    private HBox buildFilterBar() {
        searchField.setPromptText("Filter flight, route, airline...");
        searchField.setPrefWidth(185.0);
        searchField.setStyle(
                "-fx-background-color: rgba(15, 23, 42, 0.90); -fx-text-fill: #F8FAFC; "
                        + "-fx-prompt-text-fill: #94A3B8; -fx-font-size: 11.5px; "
                        + "-fx-background-radius: 6; -fx-border-color: rgba(148, 163, 184, 0.35); "
                        + "-fx-border-radius: 6; -fx-padding: 4 8 4 8;");

        HBox pills = new HBox(
                5.0,
                createFilterPill("All", "ALL"),
                createFilterPill("In Air", "IN_AIR"),
                createFilterPill("Intl", "INTERNATIONAL"),
                createFilterPill("Domestic", "DOMESTIC"),
                createFilterPill("Charter", "CHARTER"));
        pills.setAlignment(Pos.CENTER_LEFT);
        updateFilterPillStyles();

        HBox bar = new HBox(8.0, searchField, pills);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle(HUD_STYLE);
        bar.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        bar.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);
        return bar;
    }

    private Label createFilterPill(String labelText, String mode) {
        Label pill = new Label(labelText);
        pill.setCursor(Cursor.HAND);
        pill.setOnMouseClicked(e -> {
            e.consume();
            activeFilterMode = mode;
            updateFilterPillStyles();
        });
        filterPills.put(mode, pill);
        return pill;
    }

    private void updateFilterPillStyles() {
        for (Map.Entry<String, Label> entry : filterPills.entrySet()) {
            entry.getValue().setStyle(
                    entry.getKey().equals(activeFilterMode) ? FILTER_PILL_ACTIVE : FILTER_PILL_IDLE);
        }
    }

    private boolean matchesFilter(TrackedFlight tf) {
        if ("IN_AIR".equals(activeFilterMode) && !tf.inFlight) {
            return false;
        }
        if ("INTERNATIONAL".equals(activeFilterMode)
                || "DOMESTIC".equals(activeFilterMode)
                || "CHARTER".equals(activeFilterMode)) {
            String type = tf.flight.getFlightType() == null ? "" : tf.flight.getFlightType().trim().toUpperCase(Locale.ROOT);
            if (!activeFilterMode.equals(type)) {
                return false;
            }
        }
        String query = searchField.getText();
        if (query == null || query.isBlank()) {
            return true;
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        String airlineName = tf.flight.getAirline() == null ? "" : tf.flight.getAirline().getName();
        return containsCI(tf.flight.getFlightId(), needle)
                || containsCI(tf.flight.getOrigin(), needle)
                || containsCI(tf.flight.getDestination(), needle)
                || containsCI(tf.origin.getCity(), needle)
                || containsCI(tf.destination.getCity(), needle)
                || containsCI(airlineName, needle);
    }

    private static boolean containsCI(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private void initMapLayer() {
        URL resource = getClass().getResource(MAP_RESOURCE);
        Image loadedImage = null;
        if (resource != null) {
            Image candidate = new Image(resource.toExternalForm(), false);
            if (!candidate.isError() && candidate.getWidth() > 0 && candidate.getHeight() > 0) {
                loadedImage = candidate;
            }
        }

        if (loadedImage != null) {
            ImageView imageView = new ImageView(loadedImage);
            imageView.setPreserveRatio(false);
            imageView.setSmooth(true);
            imageView.fitWidthProperty().bind(mapLayer.widthProperty());
            imageView.fitHeightProperty().bind(mapLayer.heightProperty());
            mapLayer.getChildren().add(imageView);
            usingFallbackMap = false;
        } else {
            System.out.println("Radar: map image not found at " + MAP_RESOURCE + "; using graticule fallback.");
            fallbackCanvas = new Canvas();
            fallbackCanvas.widthProperty().bind(mapLayer.widthProperty());
            fallbackCanvas.heightProperty().bind(mapLayer.heightProperty());
            mapLayer.getChildren().add(fallbackCanvas);
            usingFallbackMap = true;
        }
    }

    private void updateMapBounds() {
        double availW = getWidth();
        double availH = getHeight();
        if (availW <= 0 || availH <= 0) {
            return;
        }

        double mapW = Math.min(availW, availH * 2.0);
        double mapH = mapW / 2.0;

        mapLayer.setMinSize(mapW, mapH);
        mapLayer.setPrefSize(mapW, mapH);
        mapLayer.setMaxSize(mapW, mapH);

        routeCanvas.setWidth(mapW);
        routeCanvas.setHeight(mapH);

        markerLayer.setMinSize(mapW, mapH);
        markerLayer.setPrefSize(mapW, mapH);
        markerLayer.setMaxSize(mapW, mapH);

        markerClip.setWidth(mapW);
        markerClip.setHeight(mapH);

        if (usingFallbackMap && fallbackCanvas != null) {
            drawGraticule(mapW, mapH);
        }
        tick();
    }

    private void drawGraticule(double w, double h) {
        GraphicsContext gc = fallbackCanvas.getGraphicsContext2D();
        gc.setFill(FALLBACK_BG);
        gc.fillRect(0, 0, w, h);

        for (int lon = -180; lon <= 180; lon += 30) {
            double px = xFor(lon, w);
            gc.setStroke(lon == 0 ? GRATICULE_MAJOR : GRATICULE_MINOR);
            gc.setLineWidth(lon == 0 ? 1.5 : 0.8);
            gc.strokeLine(px, 0, px, h);
        }
        for (int lat = -90; lat <= 90; lat += 30) {
            double py = yFor(lat, h);
            gc.setStroke(lat == 0 ? GRATICULE_MAJOR : GRATICULE_MINOR);
            gc.setLineWidth(lat == 0 ? 1.5 : 0.8);
            gc.strokeLine(0, py, w, py);
        }
    }

    private void tick() {
        double w = mapLayer.getPrefWidth();
        double h = mapLayer.getPrefHeight();
        if (w <= 0 || h <= 0) {
            w = mapLayer.getWidth();
            h = mapLayer.getHeight();
        }
        if (w <= 0 || h <= 0) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        pulsePhase = (pulsePhase + 0.03) % 1.0;
        int inAir = 0;
        int inactive = 0;

        for (TrackedFlight tf : trackedFlights) {
            LocalDateTime dep = tf.flight.getDepartureTime();
            LocalDateTime arr = tf.flight.getArrivalTime();

            long total = Duration.between(dep, arr).toMillis();
            double rawF = total <= 0
                    ? 1.0
                    : (double) Duration.between(dep, now).toMillis() / total;
            double f = Math.max(0.0, Math.min(1.0, rawF));

            double originLat = tf.origin.getLatitude();
            double destLat = tf.destination.getLatitude();
            double originLon = tf.origin.getLongitude();
            double destLon = tf.destination.getLongitude();

            if (Math.abs(destLon - originLon) > 180.0) {
                if (originLon < 0.0) {
                    originLon += 360.0;
                } else if (destLon < 0.0) {
                    destLon += 360.0;
                }
            }

            double lat = originLat + (destLat - originLat) * f;
            double lon = originLon + (destLon - originLon) * f;
            lon = wrapLongitude(lon);

            tf.currentLat = lat;
            tf.currentLon = lon;
            tf.inFlight = !now.isBefore(dep) && now.isBefore(arr);

            if (tf.inFlight) {
                inAir++;
            } else {
                inactive++;
            }

            boolean visible = matchesFilter(tf);
            tf.marker.setVisible(visible);
            if (!visible) {
                continue;
            }

            tf.marker.moveTo(xFor(lon, w), yFor(lat, h));

            double dx = (destLon - originLon) / 360.0 * w;
            double dy = -(destLat - originLat) / 180.0 * h;
            tf.marker.setHeading(Math.toDegrees(Math.atan2(dy, dx)));
            tf.marker.setOpacity(tf.inFlight ? ACTIVE_OPACITY : INACTIVE_OPACITY);
        }

        if (inAir != lastInAirCount || inactive != lastInactiveCount) {
            lastInAirCount = inAir;
            lastInactiveCount = inactive;
            hudCountLabel.setText("● " + inAir + " In Air   ·   ○ " + inactive + " Scheduled / Landed");
        }

        drawRoutesAndAirports(w, h);
    }

    private void drawRoutesAndAirports(double w, double h) {
        GraphicsContext gc = routeCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, w, h);

        Flight focus = hoveredFlight != null ? hoveredFlight : selectedFlight;
        boolean hasFocus = focus != null;

        // Draw flight routes (origin -> current solid, current -> destination dashed)
        for (TrackedFlight tf : trackedFlights) {
            if (!tf.marker.isVisible()) {
                continue;
            }
            boolean isFocused = hasFocus && tf.flight.equals(focus);
            Color base = tf.marker.getAccentColor();

            double flownAlpha = isFocused ? 0.92 : (tf.inFlight ? (hasFocus ? 0.25 : 0.55) : 0.16);
            double remainAlpha = isFocused ? 0.65 : (tf.inFlight ? (hasFocus ? 0.16 : 0.34) : 0.14);
            double flownWidth = isFocused ? 2.2 : 1.25;
            double remainWidth = isFocused ? 1.7 : 1.0;

            gc.setLineDashes(null);
            gc.setStroke(base.deriveColor(0, 1, 1, flownAlpha));
            gc.setLineWidth(flownWidth);
            strokeWrappedSegment(gc, tf.origin.getLongitude(), tf.origin.getLatitude(),
                    tf.currentLon, tf.currentLat, w, h);

            gc.setLineDashes(5.0, 5.0);
            gc.setStroke(base.deriveColor(0, 1, 1, remainAlpha));
            gc.setLineWidth(remainWidth);
            strokeWrappedSegment(gc, tf.currentLon, tf.currentLat,
                    tf.destination.getLongitude(), tf.destination.getLatitude(), w, h);

            if (selectedFlight != null && tf.flight.equals(selectedFlight)) {
                double px = xFor(tf.currentLon, w);
                double py = yFor(tf.currentLat, h);
                double pulseR = 12.0 + pulsePhase * 16.0;
                double pulseAlpha = (1.0 - pulsePhase) * 0.65;
                gc.setLineDashes(null);
                gc.setStroke(base.deriveColor(0, 1, 1, pulseAlpha));
                gc.setLineWidth(1.6);
                gc.strokeOval(px - pulseR, py - pulseR, pulseR * 2.0, pulseR * 2.0);
            }
        }

        gc.setLineDashes(null);
        gc.setFont(AIRPORT_FONT);

        // Draw airport dots and IATA labels for active routes
        for (Airport airport : activeAirports.values()) {
            double ax = xFor(airport.getLongitude(), w);
            double ay = yFor(airport.getLatitude(), h);
            boolean highlightPin = false;
            if (focus != null) {
                for (TrackedFlight tf : trackedFlights) {
                    if (tf.flight.equals(focus)
                            && (tf.origin.getCode().equals(airport.getCode())
                            || tf.destination.getCode().equals(airport.getCode()))) {
                        highlightPin = true;
                        break;
                    }
                }
            }

            double r = highlightPin ? 3.5 : 2.3;
            gc.setFill(highlightPin ? AIRPORT_PIN_ACTIVE : AIRPORT_PIN_IDLE);
            gc.fillOval(ax - r, ay - r, r * 2.0, r * 2.0);
            gc.setFill(highlightPin ? AIRPORT_PIN_ACTIVE : AIRPORT_LABEL_COLOR);
            gc.fillText(airport.getCode(), ax + 5.0, ay + 3.0);
        }
    }

    private static void strokeWrappedSegment(
            GraphicsContext gc,
            double lon1,
            double lat1,
            double lon2,
            double lat2,
            double w,
            double h) {
        double adjLon1 = lon1;
        double adjLon2 = lon2;
        if (Math.abs(adjLon2 - adjLon1) > 180.0) {
            if (adjLon1 < 0.0) {
                adjLon1 += 360.0;
            } else {
                adjLon2 += 360.0;
            }
            // Split at the +180 / -180 meridian
            double t = (180.0 - adjLon1) / (adjLon2 - adjLon1);
            double crossLat = lat1 + (lat2 - lat1) * t;

            double x1 = xFor(wrapLongitude(adjLon1), w);
            double y1 = yFor(lat1, h);
            double x2 = xFor(wrapLongitude(adjLon2), w);
            double y2 = yFor(lat2, h);
            double yCross = yFor(crossLat, h);

            if (adjLon2 > adjLon1) {
                gc.strokeLine(x1, y1, w, yCross);
                gc.strokeLine(0.0, yCross, x2, y2);
            } else {
                gc.strokeLine(x1, y1, 0.0, yCross);
                gc.strokeLine(w, yCross, x2, y2);
            }
            return;
        }
        gc.strokeLine(xFor(lon1, w), yFor(lat1, h), xFor(lon2, w), yFor(lat2, h));
    }

    private static double wrapLongitude(double lon) {
        return ((lon + 180.0) % 360.0 + 360.0) % 360.0 - 180.0;
    }
}
