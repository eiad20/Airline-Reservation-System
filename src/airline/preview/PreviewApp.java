package airline.preview;

import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.CharterFlight;
import airline.flights.DomesticFlight;
import airline.flights.FlightManager;
import airline.flights.InternationalFlight;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.VIPPassenger;
import java.time.LocalDateTime;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * Standalone JavaFX preview harness for testing {@link RadarView} and {@link PassportOverlay}.
 */
public class PreviewApp extends Application {

    private static final double WINDOW_WIDTH = 1280.0;
    private static final double WINDOW_HEIGHT = 800.0;
    private static final double COVER_MARGIN = 20.0;

    private RadarView radarView;

    /**
     * Launches the preview window with stub flights and a sample passenger.
     */
    @Override
    public void start(Stage stage) {
        FlightManager flightManager = buildSampleFlights();
        Passenger passenger = buildSamplePassenger();

        radarView = new RadarView(flightManager);

        PassportCover cover = new PassportCover(passenger);
        PassportOverlay overlay = new PassportOverlay(passenger, new StubStampSource());
        overlay.setCoverNode(cover);
        cover.setOnCoverClick(overlay::open);

        StackPane.setAlignment(cover, Pos.TOP_RIGHT);
        StackPane.setMargin(cover, new Insets(COVER_MARGIN));

        StackPane root = new StackPane(radarView, cover, overlay);
        Scene scene = new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT);

        stage.setTitle("Preview - radar and passport");
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> stopRadar());
        stage.show();
    }

    /**
     * Ensures the radar animation timeline stops cleanly when the application exits.
     */
    @Override
    public void stop() {
        stopRadar();
    }

    /**
     * Entry point for running the standalone preview application.
     */
    public static void main(String[] args) {
        launch(args);
    }

    private void stopRadar() {
        if (radarView != null) {
            radarView.stopAnimation();
        }
    }

    private static FlightManager buildSampleFlights() {
        FlightManager manager = new FlightManager();
        LocalDateTime now = LocalDateTime.now();

        Airline egyptAir = new Airline("EgyptAir", "MS");
        Airline emirates = new Airline("Emirates", "EK");
        Airline britishAirways = new Airline("British Airways", "BA");
        Airline ana = new Airline("All Nippon Airways", "NH");
        Airline privateJet = new Airline("Nile Executive Charter", "NX");

        Aircraft a320 = new Aircraft("Airbus A320", 150, 6);
        Aircraft b777 = new Aircraft("Boeing 777-300ER", 300, 10);
        Aircraft b787 = new Aircraft("Boeing 787-9", 240, 9);
        Aircraft g650 = new Aircraft("Gulfstream G650", 18, 2);

        // In the air: ~75% along route (departed 3h ago, lands in 1h)
        manager.addFlight(new InternationalFlight(
                "FL-1001", "CAI", "LHR",
                now.minusHours(3), now.plusHours(1),
                480.0, b787, egyptAir, true, 95.0));

        // In the air: short/medium haul departed 1.5h ago, lands in 2h
        manager.addFlight(new InternationalFlight(
                "FL-1002", "DXB", "IST",
                now.minusMinutes(90), now.plusHours(2),
                360.0, a320, emirates, false, 65.0));

        // In the air: long-haul crossing the International Date Line (Tokyo -> Los Angeles)
        manager.addFlight(new InternationalFlight(
                "FL-1003", "NRT", "LAX",
                now.minusHours(4), now.plusHours(6),
                920.0, b777, ana, true, 140.0));

        // In the air: transatlantic long haul
        manager.addFlight(new InternationalFlight(
                "FL-1004", "LHR", "JFK",
                now.minusHours(3), now.plusHours(4),
                710.0, b777, britishAirways, true, 115.0));

        // In the air: domestic flight (US)
        manager.addFlight(new DomesticFlight(
                "FL-1005", "JFK", "LAX",
                now.minusHours(2), now.plusHours(3),
                290.0, a320, britishAirways));

        // In the air: charter flight
        manager.addFlight(new CharterFlight(
                "FL-1006", "CDG", "GRU",
                now.minusHours(5), now.plusHours(6),
                1200.0, g650, privateJet, 4500.0, 6));

        // In the air: southern hemisphere route
        manager.addFlight(new InternationalFlight(
                "FL-1007", "SIN", "SYD",
                now.minusHours(2), now.plusHours(5),
                640.0, b787, emirates, true, 88.0));

        // Departing in 3 hours (clamped at origin, 35% opacity)
        manager.addFlight(new DomesticFlight(
                "FL-1008", "RUH", "JED",
                now.plusHours(3), now.plusHours(5),
                145.0, a320, emirates));

        // Departing in 2 hours (clamped at origin, 35% opacity)
        manager.addFlight(new CharterFlight(
                "FL-1009", "MAD", "FCO",
                now.plusHours(2), now.plusHours(4),
                310.0, g650, privateJet, 1800.0, 4));

        // Already arrived 1 hour ago (clamped at destination, 35% opacity)
        manager.addFlight(new InternationalFlight(
                "FL-1010", "NBO", "JNB",
                now.minusHours(5), now.minusHours(1),
                410.0, a320, egyptAir, false, 52.0));

        return manager;
    }

    private static Passenger buildSamplePassenger() {
        VIPPassenger passenger = new VIPPassenger(
                "PS-2001",
                "Ziad Salama",
                "ziad@airline.com",
                "+201012345678",
                Person.hashPassword("previewPass"),
                "EG849201",
                "Egyptian",
                1250.50,
                30
        );
        passenger.addBookingId("BK-4001");
        passenger.addBookingId("BK-4002");
        passenger.addBookingId("BK-4003");
        passenger.addBookingId("BK-4004");
        passenger.addBookingId("BK-4005");
        passenger.addBookingId("BK-4006");
        return passenger;
    }
}
