package airline.preview;

import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

/**
 * Deterministic ink-styled passport stamp node representing one visited country.
 */
public class StampView extends Group {

    private static final double STAMP_WIDTH = 94.0;
    private static final double STAMP_HEIGHT = 60.0;
    private static final double STAMP_OPACITY = 0.85;
    private static final double MIN_ANGLE_DEG = 3.0;
    private static final double MAX_ANGLE_DEG = 8.0;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ROOT);
    private static final Color[] INK_PALETTE = {
            Color.web("#1D3557"), // deep blue
            Color.web("#7F1D1D"), // dark red
            Color.web("#14532D"), // dark green
            Color.web("#4C1D95")  // dark purple
    };

    private final StampRecord record;

    /**
     * Builds a rotated, ink-coloured stamp graphic seeded deterministically by the booking ID.
     */
    public StampView(StampRecord record) {
        this.record = Objects.requireNonNull(record, "StampRecord cannot be null.");

        String seedKey = record.getBookingId() == null ? "BK-0000" : record.getBookingId();
        Random rng = new Random(seedKey.hashCode());

        Color ink = INK_PALETTE[rng.nextInt(INK_PALETTE.length)];
        String hex = toHex(ink);
        double magnitude = MIN_ANGLE_DEG + rng.nextDouble() * (MAX_ANGLE_DEG - MIN_ANGLE_DEG);
        double angle = rng.nextBoolean() ? magnitude : -magnitude;

        Rectangle outerBorder = new Rectangle(STAMP_WIDTH, STAMP_HEIGHT);
        outerBorder.setArcWidth(14.0);
        outerBorder.setArcHeight(14.0);
        outerBorder.setFill(Color.TRANSPARENT);
        outerBorder.setStroke(ink);
        outerBorder.setStrokeWidth(2.0);

        Rectangle innerBorder = new Rectangle(4.0, 4.0, STAMP_WIDTH - 8.0, STAMP_HEIGHT - 8.0);
        innerBorder.setArcWidth(10.0);
        innerBorder.setArcHeight(10.0);
        innerBorder.setFill(Color.TRANSPARENT);
        innerBorder.setStroke(ink);
        innerBorder.setStrokeWidth(0.7);
        innerBorder.setOpacity(0.65);

        String countryText = safe(record.getCountry()).toUpperCase(Locale.ROOT);
        Label countryLabel = new Label(countryText);
        countryLabel.setMaxWidth(STAMP_WIDTH - 12.0);
        countryLabel.setStyle("-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: " + hex + ";");

        Label codeLabel = new Label(letterSpace(safe(record.getDestCode()).toUpperCase(Locale.ROOT)));
        codeLabel.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: " + hex + ";");

        String dateText = record.getDate() == null ? "-" : record.getDate().format(DATE_FMT);
        Label dateLabel = new Label(dateText);
        dateLabel.setStyle("-fx-font-size: 8.5px; -fx-text-fill: " + hex + ";");

        VBox content = new VBox(2.0, countryLabel, codeLabel, dateLabel);
        content.setAlignment(Pos.CENTER);
        content.setPrefSize(STAMP_WIDTH, STAMP_HEIGHT);

        getChildren().addAll(outerBorder, innerBorder, content);
        setRotate(angle);
        setOpacity(STAMP_OPACITY);
    }

    /**
     * Returns the travel stamp record rendered by this view.
     */
    public StampRecord getRecord() {
        return record;
    }

    private static String safe(String text) {
        return (text == null || text.isBlank()) ? "-" : text.trim();
    }

    private static String letterSpace(String text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(text.charAt(i));
        }
        return sb.toString();
    }

    private static String toHex(Color c) {
        return String.format(
                Locale.ROOT,
                "#%02X%02X%02X",
                (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255),
                (int) Math.round(c.getBlue() * 255));
    }
}
