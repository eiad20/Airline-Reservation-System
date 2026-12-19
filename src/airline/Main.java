package airline;

import airline.storage.DataSeeder;
import airline.storage.FileStorage;
import airline.ui.MainFrame;
import java.io.File;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

// Starts the app: loads data/ if it exists, otherwise seeds sample data. Saves on exit.
public class Main extends Application {

    private ReservationSystem rs;
    private MainFrame frame;
    private final FileStorage storage = new FileStorage();

    @Override
    public void start(Stage stage) {
        rs = new ReservationSystem();
        boolean hasData = new File("data/flights.csv").isFile();
        try {
            if (hasData) storage.loadAll(rs); else new DataSeeder().seed(rs);
        } catch (RuntimeException e) {
            System.err.println("Could not load saved data, starting from sample data: " + e.getMessage());
            rs = new ReservationSystem();
            new DataSeeder().seed(rs);
        }
        frame = new MainFrame(rs);
        Scene scene = new Scene(frame, 1280, 820);
        var css = Main.class.getResource("/airline/ui/resources/style.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        stage.setTitle("Airline Reservation System");
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        if (frame != null) frame.shutdown();
        if (rs != null) {
            try { storage.saveAll(rs); }
            catch (RuntimeException e) { System.err.println("Could not save data: " + e.getMessage()); }
        }
    }

    public static void main(String[] args) { launch(args); }
}
