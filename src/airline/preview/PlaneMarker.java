package airline.preview;

import airline.flights.Flight;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;

/**
 * Flightradar24-style aircraft marker with callsign tag, hover feedback, and selection ring.
 */
public class PlaneMarker extends Group {

    private static final Color COLOR_DOMESTIC = Color.web("#38BDF8");
    private static final Color COLOR_INTERNATIONAL = Color.web("#FACC15");
    private static final Color COLOR_CHARTER = Color.web("#C084FC");
    private static final Color COLOR_OUTLINE = Color.web("#0B1626");
    private static final Color COLOR_RING = Color.web("#FFFFFF");

    private static final double HIT_RADIUS = 12.0;
    private static final double RING_RADIUS = 13.5;
    private static final double HOVER_SCALE = 1.25;
    private static final double TAG_IDLE_OPACITY = 0.78;
    private static final double TAG_ACTIVE_OPACITY = 1.0;

    private static final String PLANE_SVG_PATH =
            "M 9.5,0 L 3.2,-1.5 L -2.2,-9.0 L -4.8,-9.0 L -1.8,-1.5 L -7.0,-1.1 "
                    + "L -9.5,-4.2 L -11.2,-4.2 L -9.6,0 L -11.2,4.2 L -9.5,4.2 "
                    + "L -7.0,1.1 L -1.8,1.5 L -4.8,9.0 L -2.2,9.0 L 3.2,1.5 Z";
    private static final String TAG_BASE_STYLE =
            "-fx-font-family: 'Consolas', monospace; -fx-font-size: 9px; -fx-font-weight: bold; "
                    + "-fx-text-fill: #F8FAFC; -fx-background-color: rgba(11, 22, 38, 0.82); "
                    + "-fx-background-radius: 4; -fx-border-color: rgba(148, 163, 184, 0.35); "
                    + "-fx-border-radius: 4; -fx-border-width: 0.7; -fx-padding: 1 4 1 4;";
    private static final String TAG_SELECTED_STYLE =
            "-fx-font-family: 'Consolas', monospace; -fx-font-size: 9px; -fx-font-weight: bold; "
                    + "-fx-text-fill: #0B1626; -fx-background-color: #FACC15; "
                    + "-fx-background-radius: 4; -fx-border-color: #FFFFFF; "
                    + "-fx-border-radius: 4; -fx-border-width: 0.9; -fx-padding: 1 4 1 4;";

    private final Flight flight;
    private final Color accentColor;
    private final SVGPath planeIcon;
    private final Circle selectionRing;
    private final Label callsignTag;
    private boolean selected;
    private boolean hovered;
    private Consumer<Flight> onPlaneClick;
    private Consumer<Flight> onPlaneHover;

    /**
     * Creates a plane-shaped marker with callsign pill for the given flight at map coordinates.
     */
    public PlaneMarker(Flight flight, double x, double y) {
        this.flight = Objects.requireNonNull(flight, "Flight cannot be null.");
        this.accentColor = colorForType(flight.getFlightType());

        Circle hitTarget = new Circle(HIT_RADIUS, Color.TRANSPARENT);
        hitTarget.setPickOnBounds(true);

        selectionRing = new Circle(RING_RADIUS, Color.TRANSPARENT);
        selectionRing.setStroke(COLOR_RING);
        selectionRing.setStrokeWidth(1.4);
        selectionRing.getStrokeDashArray().setAll(4.0, 3.0);
        selectionRing.setVisible(false);
        selectionRing.setMouseTransparent(true);

        planeIcon = new SVGPath();
        planeIcon.setContent(PLANE_SVG_PATH);
        planeIcon.setFill(accentColor);
        planeIcon.setStroke(COLOR_OUTLINE);
        planeIcon.setStrokeWidth(0.8);
        planeIcon.setEffect(new DropShadow(6.0, 0.0, 0.0, accentColor.deriveColor(0, 1, 1, 0.55)));

        String idText = flight.getFlightId() == null ? "-" : flight.getFlightId();
        callsignTag = new Label(idText);
        callsignTag.setStyle(TAG_BASE_STYLE);
        callsignTag.setOpacity(TAG_IDLE_OPACITY);
        callsignTag.setLayoutX(11.0);
        callsignTag.setLayoutY(-15.0);
        callsignTag.setMouseTransparent(true);

        getChildren().addAll(hitTarget, selectionRing, planeIcon, callsignTag);
        setCursor(Cursor.HAND);
        moveTo(x, y);

        setOnMouseEntered(e -> {
            hovered = true;
            updateVisualState();
            if (onPlaneHover != null) {
                onPlaneHover.accept(this.flight);
            }
        });
        setOnMouseExited(e -> {
            hovered = false;
            updateVisualState();
            if (onPlaneHover != null) {
                onPlaneHover.accept(null);
            }
        });
        addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            e.consume();
            if (onPlaneClick != null) {
                onPlaneClick.accept(this.flight);
            }
        });
    }

    /**
     * Repositions this marker without recreating any scene graph nodes.
     */
    public void moveTo(double x, double y) {
        setLayoutX(x);
        setLayoutY(y);
    }

    /**
     * Rotates the aircraft silhouette to face the given screen heading in degrees (0 = east).
     */
    public void setHeading(double angleDeg) {
        planeIcon.setRotate(angleDeg);
    }

    /**
     * Toggles the selected highlight ring and callsign pill style on this marker.
     */
    public void setSelected(boolean selected) {
        this.selected = selected;
        updateVisualState();
    }

    /**
     * Returns the flight represented by this marker.
     */
    public Flight getFlight() {
        return flight;
    }

    /**
     * Returns the accent colour assigned to this marker's flight type.
     */
    public Color getAccentColor() {
        return accentColor;
    }

    /**
     * Registers a click handler invoked when the user clicks this aircraft marker.
     */
    public void setOnPlaneClick(Consumer<Flight> handler) {
        this.onPlaneClick = handler;
    }

    /**
     * Registers a hover handler invoked with the flight on mouse enter and {@code null} on exit.
     */
    public void setOnPlaneHover(Consumer<Flight> handler) {
        this.onPlaneHover = handler;
    }

    /**
     * Returns the accent colour for a flight type label (case-insensitive).
     */
    public static Color colorForType(String flightType) {
        if (flightType == null) {
            return COLOR_DOMESTIC;
        }
        String normalized = flightType.trim().toUpperCase(Locale.ROOT);
        if ("INTERNATIONAL".equals(normalized)) {
            return COLOR_INTERNATIONAL;
        }
        if ("CHARTER".equals(normalized)) {
            return COLOR_CHARTER;
        }
        return COLOR_DOMESTIC;
    }

    private void updateVisualState() {
        boolean emphasized = hovered || selected;
        double scale = emphasized ? HOVER_SCALE : 1.0;
        planeIcon.setScaleX(scale);
        planeIcon.setScaleY(scale);
        selectionRing.setVisible(selected);
        callsignTag.setStyle(selected ? TAG_SELECTED_STYLE : TAG_BASE_STYLE);
        callsignTag.setOpacity(emphasized ? TAG_ACTIVE_OPACITY : TAG_IDLE_OPACITY);
    }
}
