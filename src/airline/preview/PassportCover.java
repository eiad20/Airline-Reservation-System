package airline.preview;

import airline.users.Passenger;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;

/**
 * Small deep-navy passport cover widget that opens the full passport overlay on click.
 */
public class PassportCover extends StackPane {

    private static final double COVER_WIDTH = 72.0;
    private static final double COVER_HEIGHT = 96.0;
    private static final double HOVER_SCALE = 1.03;

    private static final Color NAVY_COVER = Color.web("#0F2347");
    private static final Color NAVY_SPINE = Color.web("#09162E");
    private static final Color GOLD = Color.web("#D4AF37");
    private static final Color SHADOW_COLOR = Color.rgb(0, 0, 0, 0.35);

    private final Passenger passenger;
    private Runnable onCoverClick;

    /**
     * Creates a crisp passport cover button for the given passenger (nullable).
     */
    public PassportCover(Passenger passenger) {
        this.passenger = passenger;

        setMinSize(COVER_WIDTH, COVER_HEIGHT);
        setPrefSize(COVER_WIDTH, COVER_HEIGHT);
        setMaxSize(COVER_WIDTH, COVER_HEIGHT);
        setCursor(Cursor.HAND);

        Rectangle base = new Rectangle(COVER_WIDTH, COVER_HEIGHT, NAVY_COVER);
        base.setArcWidth(8.0);
        base.setArcHeight(8.0);
        base.setEffect(new DropShadow(10.0, 0.0, 4.0, SHADOW_COLOR));

        Rectangle spine = new Rectangle(6.0, COVER_HEIGHT, NAVY_SPINE);
        spine.setArcWidth(4.0);
        spine.setArcHeight(4.0);
        StackPane.setAlignment(spine, Pos.CENTER_LEFT);

        Rectangle goldBorder = new Rectangle(COVER_WIDTH - 10.0, COVER_HEIGHT - 10.0, Color.TRANSPARENT);
        goldBorder.setArcWidth(5.0);
        goldBorder.setArcHeight(5.0);
        goldBorder.setStroke(GOLD);
        goldBorder.setStrokeWidth(2.0);

        Label title = new Label("P A S S P O R T");
        title.setStyle("-fx-font-size: 6.5px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");

        Circle emblemOuter = new Circle(11.0, Color.TRANSPARENT);
        emblemOuter.setStroke(GOLD);
        emblemOuter.setStrokeWidth(1.5);

        Circle emblemInner = new Circle(6.5, Color.TRANSPARENT);
        emblemInner.setStroke(GOLD);
        emblemInner.setStrokeWidth(0.9);

        Line emblemHoriz = new Line(-9.0, 0.0, 9.0, 0.0);
        emblemHoriz.setStroke(GOLD);
        emblemHoriz.setStrokeWidth(0.9);

        Line emblemVert = new Line(0.0, -9.0, 0.0, 9.0);
        emblemVert.setStroke(GOLD);
        emblemVert.setStrokeWidth(0.9);

        StackPane emblem = new StackPane(emblemOuter, emblemInner, emblemHoriz, emblemVert);

        String subtitleText = (passenger != null && passenger.getRole() != null && !passenger.getRole().isBlank())
                ? passenger.getRole().trim().toUpperCase()
                : "TRAVEL";
        Label subtitle = new Label(subtitleText);
        subtitle.setStyle("-fx-font-size: 6px; -fx-font-weight: bold; -fx-text-fill: #E6C766;");

        VBox content = new VBox(8.0, title, emblem, subtitle);
        content.setAlignment(Pos.CENTER);

        getChildren().addAll(base, spine, goldBorder, content);

        setOnMouseEntered(e -> {
            setScaleX(HOVER_SCALE);
            setScaleY(HOVER_SCALE);
        });
        setOnMouseExited(e -> {
            setScaleX(1.0);
            setScaleY(1.0);
        });
        addEventHandler(MouseEvent.MOUSE_CLICKED, e -> {
            e.consume();
            if (onCoverClick != null) {
                onCoverClick.run();
            }
        });
    }

    /**
     * Returns the passenger associated with this passport cover (may be {@code null}).
     */
    public Passenger getPassenger() {
        return passenger;
    }

    /**
     * Sets the callback executed when the passport cover is clicked.
     */
    public void setOnCoverClick(Runnable handler) {
        this.onCoverClick = handler;
    }
}
