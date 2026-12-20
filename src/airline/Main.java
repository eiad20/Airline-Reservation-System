package airline;

import airline.storage.DataSeeder;
import airline.storage.FileStorage;
import airline.ui.MainFrame;
import java.nio.file.Files;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

// app entry point that loads saved csv files or seeds initial data and saves changes automatically
public class Main extends Application {

    private ReservationSystem rs;
    private MainFrame frame;
    private final FileStorage storage = new FileStorage();

    @Override
    public void start(Stage stage) {
        rs = new ReservationSystem();
        boolean hasData = Files.isRegularFile(storage.getDataDir().resolve("flights.csv"))
                || Files.isRegularFile(storage.getDataDir().resolve("users.csv"));
        try {
            if (hasData) {
                java.util.List<String> warnings = storage.loadAllLenient(rs);
                if (!warnings.isEmpty()) {
                    try {
                        var backup = storage.backupExistingCsvs();
                        System.err.println("Skipped " + warnings.size()
                                + " corrupt CSV row(s); original CSVs backed up to: " + backup);
                    } catch (java.io.IOException backupErr) {
                        System.err.println("Could not back up CSVs: " + backupErr.getMessage());
                    }
                    for (String w : warnings) {
                        System.err.println("  - " + w);
                    }
                }
            } else {
                DataSeeder seeder = new DataSeeder();
                seeder.seed(rs);
                seeder.seedDemoShowcase(rs);
                // write initial seeded csv files right away so data/ is ready on first run
                storage.saveAll(rs);
            }
        } catch (RuntimeException e) {
            System.err.println("Could not load saved data: " + e.getMessage());
            try {
                var backup = storage.backupExistingCsvs();
                if (backup != null) {
                    System.err.println("Backed up existing CSVs before re-seeding to: " + backup);
                }
            } catch (java.io.IOException backupErr) {
                System.err.println("Could not back up existing CSVs: " + backupErr.getMessage());
            }
            rs = new ReservationSystem();
            DataSeeder seeder = new DataSeeder();
            seeder.seed(rs);
            seeder.seedDemoShowcase(rs);
            try {
                storage.saveAll(rs);
            } catch (RuntimeException ignored) {
                // keep launching even if data dir is read-only
            }
        }
        frame = new MainFrame(rs, storage);
        frame.attachWindowControls(stage);
        Scene scene = new Scene(frame, 1280, 820);
        var css = Main.class.getResource("/airline/ui/resources/style.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        var iconStream = Main.class.getResourceAsStream("/airline/ui/resources/app-icon.png");
        if (iconStream != null) {
            stage.getIcons().add(new Image(iconStream));
        }
        stage.initStyle(StageStyle.UNDECORATED);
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
