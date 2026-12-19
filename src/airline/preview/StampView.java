package airline.preview;

import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.TextAlignment;

/**
 * Deterministic crisp vector passport stamp with country-specific frames, emblems, and ink colours.
 */
public class StampView extends Group {

    private static final double STAMP_WIDTH = 98.0;
    private static final double STAMP_HEIGHT = 64.0;
    private static final double STAMP_OPACITY = 0.88;
    private static final double MIN_ANGLE_DEG = 3.0;
    private static final double MAX_ANGLE_DEG = 8.0;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ROOT);

    private static final Color INK_BLUE = Color.web("#1D3557");
    private static final Color INK_CRIMSON = Color.web("#991B1B");
    private static final Color INK_EMERALD = Color.web("#14532D");
    private static final Color INK_PURPLE = Color.web("#4C1D95");

    private static final Set<String> SCHENGEN_CODES = Set.of("FR", "DE", "ES", "IT", "NL");
    private static final Set<String> MENA_CODES = Set.of("EG", "AE", "QA", "SA", "TR");
    private static final Set<String> STADIUM_CODES = Set.of("US", "GB", "CA", "BR");

    private final StampRecord record;

    /**
     * Builds a rotated, country-styled vector ink stamp seeded deterministically by the booking ID.
     */
    public StampView(StampRecord record) {
        this.record = Objects.requireNonNull(record, "StampRecord cannot be null.");

        String seedKey = record.getBookingId() == null ? "BK-0000" : record.getBookingId();
        Random rng = new Random(seedKey.hashCode());

        String iso = record.getCountryCode() == null
                ? ""
                : record.getCountryCode().trim().toUpperCase(Locale.ROOT);
        Color ink = inkForCountry(iso, rng);
        String hex = toHex(ink);

        double magnitude = MIN_ANGLE_DEG + rng.nextDouble() * (MAX_ANGLE_DEG - MIN_ANGLE_DEG);
        double angle = rng.nextBoolean() ? magnitude : -magnitude;

        buildFrame(iso, ink);

        Label motifLabel = new Label(motifForCountry(iso));
        motifLabel.setAlignment(Pos.CENTER);
        motifLabel.setTextAlignment(TextAlignment.CENTER);
        motifLabel.setStyle("-fx-font-size: 6.8px; -fx-font-weight: bold; -fx-text-fill: " + hex + ";");

        String countryText = safe(record.getCountry()).toUpperCase(Locale.ROOT);
        double countryFont = countryFontSize(countryText);
        Label countryLabel = new Label(countryText);
        countryLabel.setMaxWidth(STAMP_WIDTH - 14.0);
        countryLabel.setAlignment(Pos.CENTER);
        countryLabel.setTextAlignment(TextAlignment.CENTER);
        countryLabel.setStyle("-fx-font-size: " + countryFont + "px; -fx-font-weight: bold; -fx-text-fill: " + hex + ";");

        Label codeLabel = new Label(letterSpace(safe(record.getDestCode()).toUpperCase(Locale.ROOT)));
        codeLabel.setAlignment(Pos.CENTER);
        codeLabel.setStyle("-fx-font-size: 9px; -fx-font-weight: bold; -fx-text-fill: " + hex + ";");

        String dateText = record.getDate() == null ? "-" : record.getDate().format(DATE_FMT);
        Label dateLabel = new Label(dateText);
        dateLabel.setAlignment(Pos.CENTER);
        dateLabel.setStyle("-fx-font-size: 7.8px; -fx-text-fill: " + hex + ";");

        VBox content = new VBox(1.5, motifLabel, countryLabel, codeLabel, dateLabel);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(5.0, 6.0, 5.0, 6.0));
        content.setMinSize(STAMP_WIDTH, STAMP_HEIGHT);
        content.setPrefSize(STAMP_WIDTH, STAMP_HEIGHT);
        content.setMaxSize(STAMP_WIDTH, STAMP_HEIGHT);

        if ("JP".equals(iso)) {
            Circle sun = new Circle(4.0, ink.deriveColor(0, 1, 1, 0.30));
            sun.setStroke(ink);
            sun.setStrokeWidth(1.0);
            HBox jpHeader = new HBox(4.0, sun, motifLabel);
            jpHeader.setAlignment(Pos.CENTER);
            content.getChildren().set(0, jpHeader);
        }

        getChildren().add(content);

        Tooltip.install(this, new Tooltip(
                safe(record.getCountry()) + " (" + safe(record.getDestCode()) + ") · " + dateText));

        setRotate(angle);
        setOpacity(STAMP_OPACITY);
    }

    /**
     * Returns the travel stamp record rendered by this view.
     */
    public StampRecord getRecord() {
        return record;
    }

    private void buildFrame(String iso, Color ink) {
        if (STADIUM_CODES.contains(iso)) {
            // Pill / stadium customs seal so top & bottom text never collides with the curve
            Rectangle outer = new Rectangle(STAMP_WIDTH, STAMP_HEIGHT);
            outer.setArcWidth(26.0);
            outer.setArcHeight(26.0);
            outer.setFill(Color.TRANSPARENT);
            outer.setStroke(ink);
            outer.setStrokeWidth(2.0);

            Rectangle inner = new Rectangle(3.5, 3.5, STAMP_WIDTH - 7.0, STAMP_HEIGHT - 7.0);
            inner.setArcWidth(20.0);
            inner.setArcHeight(20.0);
            inner.setFill(Color.TRANSPARENT);
            inner.setStroke(ink);
            inner.setStrokeWidth(0.8);
            inner.getStrokeDashArray().setAll(3.0, 2.0);
            getChildren().addAll(outer, inner);
        } else if (MENA_CODES.contains(iso)) {
            // Octagonal chamfered entry stamp
            double c = 9.0;
            Polygon outer = new Polygon(
                    c, 0.0, STAMP_WIDTH - c, 0.0,
                    STAMP_WIDTH, c, STAMP_WIDTH, STAMP_HEIGHT - c,
                    STAMP_WIDTH - c, STAMP_HEIGHT, c, STAMP_HEIGHT,
                    0.0, STAMP_HEIGHT - c, 0.0, c);
            outer.setFill(Color.TRANSPARENT);
            outer.setStroke(ink);
            outer.setStrokeWidth(2.0);

            double ic = 7.5;
            double m = 3.5;
            Polygon inner = new Polygon(
                    m + ic, m, STAMP_WIDTH - m - ic, m,
                    STAMP_WIDTH - m, m + ic, STAMP_WIDTH - m, STAMP_HEIGHT - m - ic,
                    STAMP_WIDTH - m - ic, STAMP_HEIGHT - m, m + ic, STAMP_HEIGHT - m,
                    m, STAMP_HEIGHT - m - ic, m, m + ic);
            inner.setFill(Color.TRANSPARENT);
            inner.setStroke(ink);
            inner.setStrokeWidth(0.75);
            getChildren().addAll(outer, inner);
        } else if ("JP".equals(iso) || "RU".equals(iso)) {
            // Crisp sharp-cornered double-bordered frame
            Rectangle outer = new Rectangle(STAMP_WIDTH, STAMP_HEIGHT);
            outer.setArcWidth(4.0);
            outer.setArcHeight(4.0);
            outer.setFill(Color.TRANSPARENT);
            outer.setStroke(ink);
            outer.setStrokeWidth(2.2);

            Rectangle inner = new Rectangle(4.0, 4.0, STAMP_WIDTH - 8.0, STAMP_HEIGHT - 8.0);
            inner.setFill(Color.TRANSPARENT);
            inner.setStroke(ink);
            inner.setStrokeWidth(0.9);
            getChildren().addAll(outer, inner);
        } else {
            // Schengen / international rounded rectangle
            Rectangle outer = new Rectangle(STAMP_WIDTH, STAMP_HEIGHT);
            outer.setArcWidth(14.0);
            outer.setArcHeight(14.0);
            outer.setFill(Color.TRANSPARENT);
            outer.setStroke(ink);
            outer.setStrokeWidth(2.0);

            Rectangle inner = new Rectangle(3.5, 3.5, STAMP_WIDTH - 7.0, STAMP_HEIGHT - 7.0);
            inner.setArcWidth(10.0);
            inner.setArcHeight(10.0);
            inner.setFill(Color.TRANSPARENT);
            inner.setStroke(ink);
            inner.setStrokeWidth(0.75);
            if (SCHENGEN_CODES.contains(iso)) {
                inner.getStrokeDashArray().setAll(4.0, 2.5);
            }
            getChildren().addAll(outer, inner);
        }
    }

    private static double countryFontSize(String countryText) {
        int len = countryText.length();
        if (len >= 14) {
            return 7.8;
        }
        if (len >= 11) {
            return 8.6;
        }
        return 10.2;
    }

    private static Color inkForCountry(String iso, Random rng) {
        if ("JP".equals(iso) || "RU".equals(iso)) {
            return INK_CRIMSON;
        }
        if (SCHENGEN_CODES.contains(iso) || "GB".equals(iso) || "US".equals(iso)) {
            return INK_BLUE;
        }
        if (MENA_CODES.contains(iso)) {
            return INK_EMERALD;
        }
        if ("AU".equals(iso) || "SG".equals(iso) || "IN".equals(iso)) {
            return INK_PURPLE;
        }
        Color[] palette = {INK_BLUE, INK_CRIMSON, INK_EMERALD, INK_PURPLE};
        return palette[rng.nextInt(palette.length)];
    }

    private static String motifForCountry(String iso) {
        if ("RU".equals(iso)) {
            return "★ ☭ · ENTRY · ☭ ★";
        }
        if (SCHENGEN_CODES.contains(iso)) {
            return "★ EU · " + iso + " · ✈ ★";
        }
        if ("GB".equals(iso)) {
            return "◆ UK IMMIGRATION ◆";
        }
        if ("JP".equals(iso)) {
            return "LANDING · JP";
        }
        if ("US".equals(iso)) {
            return "★ ADMITTED · US ★";
        }
        if (MENA_CODES.contains(iso)) {
            return "✦ ENTRY · " + iso + " ✦";
        }
        if (!iso.isEmpty()) {
            return "✈ ENTRY · " + iso;
        }
        return "✈ ARRIVAL";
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
