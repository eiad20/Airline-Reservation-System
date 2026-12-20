package airline.ui;

import airline.exceptions.AirlineException;
import airline.exceptions.InvalidInputException;
import javafx.application.Platform;
import javafx.scene.control.Alert;

/**
 * Shared UI error helper (owned by M5).
 *
 * Usage in any panel:
 *   UiErrors.run(() -> {
 *       rs.getBookingManager().cancelBooking(id);
 *   });
 *
 * Managers throw exceptions; this class is the single place that shows them.
 */
public final class UiErrors {

    /** Like Runnable, but allowed to throw AirlineException. */
    @FunctionalInterface
    public interface Action {
        void run() throws AirlineException;
    }

    private UiErrors() { }

    /** @return true if the action succeeded, false if an error was shown. */
    public static boolean run(Action action) {
        try {
            action.run();
            return true;
        } catch (AirlineException | InvalidInputException e) {
            show(e.getMessage());
            return false;
        } catch (NumberFormatException e) {
            show("Please enter a valid numeric value.");
            return false;
        }
    }

    private static void show(String message) {
        Runnable r = () -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        };
        if (Platform.isFxApplicationThread()) r.run(); else Platform.runLater(r);
    }
}
