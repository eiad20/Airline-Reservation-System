package airline.preview;

import airline.users.FrequentFlyer;
import airline.users.Passenger;
import airline.users.VIPPassenger;
import javafx.animation.Interpolator;
import javafx.animation.TranslateTransition;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * Small deep-navy passport cover widget with a compass rose emblem, e-passport chip symbol,
 * and tier-colored foil (VIP gold shimmer, Frequent Flyer silver shimmer, Regular plain bronze).
 */
public class PassportCover extends StackPane {

    private static final double COVER_WIDTH = 72.0;
    private static final double COVER_HEIGHT = 96.0;
    private static final double HOVER_SCALE = 1.03;

    private static final Color NAVY_COVER = Color.web("#0F2347");
    private static final Color NAVY_SPINE = Color.web("#09162E");
    private static final Color SHADOW_COLOR = Color.rgb(0, 0, 0, 0.35);

    private enum Tier {
        VIP(Color.web("#D4AF37"), Color.web("#F3DC8A"), Color.web("#9C7A1E"), Color.rgb(255, 236, 160, 0.75)),
        FREQUENT(Color.web("#C3CCD8"), Color.web("#F1F5F9"), Color.web("#7D8A9C"), Color.rgb(255, 255, 255, 0.70)),
        REGULAR(Color.web("#B8794A"), Color.web("#D9A27A"), Color.web("#7A4A2A"), null);

        final Color main;
        final Color light;
        final Color dark;
        final Color shimmer;

        Tier(Color main, Color light, Color dark, Color shimmer) {
            this.main = main;
            this.light = light;
            this.dark = dark;
            this.shimmer = shimmer;
        }
    }

    private final Passenger passenger;
    private Runnable onCoverClick;

    /**
     * Creates a crisp passport cover button for the given passenger (nullable).
     */
    public PassportCover(Passenger passenger) {
        this.passenger = passenger;
        Tier tier = passenger instanceof VIPPassenger ? Tier.VIP
                : passenger instanceof FrequentFlyer ? Tier.FREQUENT
                : Tier.REGULAR;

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

        Rectangle foilBorder = new Rectangle(COVER_WIDTH - 10.0, COVER_HEIGHT - 10.0, Color.TRANSPARENT);
        foilBorder.setArcWidth(5.0);
        foilBorder.setArcHeight(5.0);
        foilBorder.setStroke(tier.main);
        foilBorder.setStrokeWidth(tier == Tier.REGULAR ? 1.6 : 2.0);

        Label title = new Label("P A S S P O R T");
        title.setStyle("-fx-font-size: 6.5px; -fx-font-weight: bold; -fx-text-fill: " + toHex(tier.main) + ";");

        Group compass = buildCompassRose(tier);

        String subtitleText = (passenger != null && passenger.getRole() != null && !passenger.getRole().isBlank())
                ? passenger.getRole().trim().toUpperCase()
                : "TRAVEL";
        Label subtitle = new Label(subtitleText);
        subtitle.setStyle("-fx-font-size: 6px; -fx-font-weight: bold; -fx-text-fill: " + toHex(tier.light) + ";");

        Group chip = buildChipSymbol(tier);

        VBox content = new VBox(5.0, title, compass, subtitle, chip);
        content.setAlignment(Pos.CENTER);

        getChildren().addAll(base, spine, foilBorder, content);

        // Foil shimmer sweep for VIP (gold) and Frequent Flyer (silver) on hover
        TranslateTransition shimmerSweep = null;
        if (tier.shimmer != null) {
            Rectangle shimmer = new Rectangle(22.0, COVER_HEIGHT * 1.6);
            shimmer.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                    new Stop(0.0, Color.TRANSPARENT),
                    new Stop(0.5, tier.shimmer),
                    new Stop(1.0, Color.TRANSPARENT)));
            shimmer.setRotate(22.0);
            shimmer.setMouseTransparent(true);
            shimmer.setLayoutX((COVER_WIDTH - 22.0) / 2.0);
            shimmer.setLayoutY(-(COVER_HEIGHT * 0.3));
            shimmer.setTranslateX(-COVER_WIDTH);

            // plain Pane (no auto layout) sized exactly to the cover so the shine stays vertically centered
            Pane shimmerLayer = new Pane(shimmer);
            shimmerLayer.setMinSize(COVER_WIDTH, COVER_HEIGHT);
            shimmerLayer.setPrefSize(COVER_WIDTH, COVER_HEIGHT);
            shimmerLayer.setMaxSize(COVER_WIDTH, COVER_HEIGHT);
            shimmerLayer.setMouseTransparent(true);
            Rectangle shimmerClip = new Rectangle(COVER_WIDTH, COVER_HEIGHT);
            shimmerClip.setArcWidth(8.0);
            shimmerClip.setArcHeight(8.0);
            shimmerLayer.setClip(shimmerClip);
            getChildren().add(shimmerLayer);

            shimmerSweep = new TranslateTransition(Duration.millis(650.0), shimmer);
            shimmerSweep.setFromX(-COVER_WIDTH);
            shimmerSweep.setToX(COVER_WIDTH);
            shimmerSweep.setInterpolator(Interpolator.EASE_BOTH);
        }

        final TranslateTransition sweep = shimmerSweep;
        setOnMouseEntered(e -> {
            setScaleX(HOVER_SCALE);
            setScaleY(HOVER_SCALE);
            if (sweep != null) {
                sweep.playFromStart();
            }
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
     * Builds an 8-point compass rose: 4 long cardinal points split into light/dark faceted halves,
     * with 4 shorter diagonal points behind, plus a tiny "N" marker.
     */
    private static Group buildCompassRose(Tier tier) {
        Group diagonals = buildStar(8.5, 2.0, tier.dark, tier.main);
        diagonals.setRotate(45.0);
        diagonals.setOpacity(0.85);

        Group cardinals = buildStar(14.0, 3.2, tier.light, tier.main);

        Polygon hub = new Polygon(0.0, -1.6, 1.6, 0.0, 0.0, 1.6, -1.6, 0.0);
        hub.setFill(NAVY_COVER);
        hub.setStroke(tier.light);
        hub.setStrokeWidth(0.6);

        Label north = new Label("N");
        north.setStyle("-fx-font-size: 5px; -fx-font-weight: bold; -fx-text-fill: " + toHex(tier.light) + ";");
        north.setLayoutX(-1.8);
        north.setLayoutY(-21.5);

        return new Group(diagonals, cardinals, hub, north);
    }

    private static Group buildStar(double tipLen, double inner, Color lightFacet, Color darkFacet) {
        Group star = new Group();
        double[][] tips = {{0, -tipLen}, {tipLen, 0}, {0, tipLen}, {-tipLen, 0}};
        double[][] inners = {{-inner, -inner}, {inner, -inner}, {inner, inner}, {-inner, inner}};
        for (int i = 0; i < 4; i++) {
            double[] tip = tips[i];
            double[] left = inners[i];
            double[] right = inners[(i + 1) % 4];
            Polygon a = new Polygon(0.0, 0.0, tip[0], tip[1], left[0], left[1]);
            a.setFill(lightFacet);
            Polygon b = new Polygon(0.0, 0.0, tip[0], tip[1], right[0], right[1]);
            b.setFill(darkFacet);
            star.getChildren().addAll(a, b);
        }
        return star;
    }

    /**
     * Builds the ICAO e-passport (biometric chip) symbol: a rounded rectangle with a centered lens and bar.
     */
    private static Group buildChipSymbol(Tier tier) {
        Rectangle frame = new Rectangle(-6.0, -4.0, 12.0, 8.0);
        frame.setArcWidth(2.0);
        frame.setArcHeight(2.0);
        frame.setFill(Color.TRANSPARENT);
        frame.setStroke(tier.main);
        frame.setStrokeWidth(0.8);

        Line bar = new Line(-6.0, 0.0, 6.0, 0.0);
        bar.setStroke(tier.main);
        bar.setStrokeWidth(0.7);

        Circle lens = new Circle(0.0, 0.0, 2.1, NAVY_COVER);
        lens.setStroke(tier.main);
        lens.setStrokeWidth(0.8);

        return new Group(frame, bar, lens);
    }

    private static String toHex(Color c) {
        return String.format("#%02X%02X%02X",
                (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255),
                (int) Math.round(c.getBlue() * 255));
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
