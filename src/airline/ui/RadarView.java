package airline.ui;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Animated radar visualization (owned by M5). Self-contained: it does not
 * depend on any other module. Later the dashboard can call addBlip(...)
 * for each active flight.
 *
 * Angles are in degrees, 0 = pointing right, increasing clockwise on screen.
 * Distance is 0..1 of the radius (0 = center, 1 = outer ring).
 */
public class RadarView extends Pane {

    private record Blip(double angleDeg, double distance) { }

    private final Canvas canvas = new Canvas(360, 360);
    private final List<Blip> blips = new ArrayList<>();
    private final AnimationTimer timer;
    private double sweepDeg = 0;
    private long lastNanos = 0;

    public RadarView() {
        getChildren().add(canvas);
        canvas.widthProperty().bind(widthProperty());
        canvas.heightProperty().bind(heightProperty());
        setMinSize(120, 120);
        setPrefSize(360, 360);

        Random rnd = new Random();
        for (int i = 0; i < 6; i++) {
            blips.add(new Blip(rnd.nextDouble() * 360, 0.2 + rnd.nextDouble() * 0.7));
        }

        timer = new AnimationTimer() {
            @Override public void handle(long now) {
                if (lastNanos != 0) {
                    double dt = (now - lastNanos) / 1_000_000_000.0;
                    sweepDeg = (sweepDeg + 90 * dt) % 360; // 90 degrees per second
                }
                lastNanos = now;
                draw();
            }
        };
        timer.start();
    }

    public void addBlip(double angleDeg, double distance) {
        blips.add(new Blip(angleDeg, Math.max(0, Math.min(1, distance))));
    }

    public void clearBlips() { blips.clear(); }

    public void stop() { timer.stop(); }

    private void draw() {
        double w = canvas.getWidth(), h = canvas.getHeight();
        double cx = w / 2, cy = h / 2, r = Math.min(w, h) / 2 - 6;
        if (r <= 0) return;
        GraphicsContext g = canvas.getGraphicsContext2D();

        g.setFill(Color.web("#04140a"));
        g.fillRect(0, 0, w, h);

        g.setStroke(Color.web("#1f7a3a"));
        g.setLineWidth(1);
        for (int i = 1; i <= 4; i++) {
            double rr = r * i / 4;
            g.strokeOval(cx - rr, cy - rr, rr * 2, rr * 2);
        }
        g.strokeLine(cx - r, cy, cx + r, cy);
        g.strokeLine(cx, cy - r, cx, cy + r);

        // Fading trail behind the sweep line
        for (int i = 0; i < 40; i++) {
            double a = Math.toRadians(sweepDeg - i * 1.5);
            g.setStroke(Color.rgb(60, 255, 120, 0.35 * (1 - i / 40.0)));
            g.setLineWidth(2);
            g.strokeLine(cx, cy, cx + Math.cos(a) * r, cy + Math.sin(a) * r);
        }
        double a = Math.toRadians(sweepDeg);
        g.setStroke(Color.web("#5CFF8A"));
        g.setLineWidth(2);
        g.strokeLine(cx, cy, cx + Math.cos(a) * r, cy + Math.sin(a) * r);

        // Blips glow brightest right after the sweep passes over them
        for (Blip b : blips) {
            double diff = (sweepDeg - b.angleDeg() + 360) % 360;
            double alpha = Math.max(0.15, 1 - diff / 360.0);
            double bx = cx + Math.cos(Math.toRadians(b.angleDeg())) * r * b.distance();
            double by = cy + Math.sin(Math.toRadians(b.angleDeg())) * r * b.distance();
            g.setFill(Color.rgb(120, 255, 160, alpha));
            g.fillOval(bx - 4, by - 4, 8, 8);
        }
    }
}
