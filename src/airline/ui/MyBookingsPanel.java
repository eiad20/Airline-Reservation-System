package airline.ui;

import airline.exceptions.AirlineException;
import airline.exceptions.InvalidInputException;
import airline.users.Passenger;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * Module 2 bookings panel with custom animated Change Seat cabin picker and Cancel Booking stamp overlay.
 */
public class MyBookingsPanel extends StackPane {

    /**
     * Immutable view projection of a booking row, decoupling the UI from unfinished M3 classes.
     */
    public static final class BookingSummary {
        private final String bookingId;
        private final String flightId;
        private final String route;
        private final String departureText;
        private final String seatNumber;
        private final String seatClass;
        private final String status;
        private final double price;
        private final List<String> availableSeats;
        private final String modificationLockReason;

        /**
         * Creates an immutable booking card summary (modifiable by default).
         */
        public BookingSummary(
                String bookingId,
                String flightId,
                String route,
                String departureText,
                String seatNumber,
                String seatClass,
                String status,
                double price,
                List<String> availableSeats) {
            this(bookingId, flightId, route, departureText, seatNumber, seatClass, status, price, availableSeats, null);
        }

        /**
         * Creates an immutable booking card summary with an optional modification lock reason
         * (e.g., when the flight is already in the air, landed, or within the pre-departure cutoff).
         */
        public BookingSummary(
                String bookingId,
                String flightId,
                String route,
                String departureText,
                String seatNumber,
                String seatClass,
                String status,
                double price,
                List<String> availableSeats,
                String modificationLockReason) {
            this.bookingId = bookingId;
            this.flightId = flightId;
            this.route = route;
            this.departureText = departureText;
            this.seatNumber = seatNumber;
            this.seatClass = seatClass;
            this.status = status;
            this.price = price;
            this.availableSeats = availableSeats == null
                    ? Collections.emptyList()
                    : List.copyOf(availableSeats);
            this.modificationLockReason = (modificationLockReason == null || modificationLockReason.isBlank())
                    ? null
                    : modificationLockReason.trim();
        }

        public String getBookingId() { return bookingId; }
        public String getFlightId() { return flightId; }
        public String getRoute() { return route; }
        public String getDepartureText() { return departureText; }
        public String getSeatNumber() { return seatNumber; }
        public String getSeatClass() { return seatClass; }
        public String getStatus() { return status; }
        public double getPrice() { return price; }
        public List<String> getAvailableSeats() { return availableSeats; }
        public boolean isModifiable() { return modificationLockReason == null; }
        public String getModificationLockReason() { return modificationLockReason; }
    }

    /**
     * Immutable boarding-pass projection returned by {@link BookingService#getTicket(String)}.
     */
    public static final class TicketSummary {
        private final String ticketId;
        private final String bookingId;
        private final String passengerName;
        private final String flightId;
        private final String route;
        private final String departureText;
        private final String seatNumber;
        private final String seatClass;
        private final double price;

        /**
         * Creates an immutable ticket view model.
         */
        public TicketSummary(
                String ticketId,
                String bookingId,
                String passengerName,
                String flightId,
                String route,
                String departureText,
                String seatNumber,
                String seatClass,
                double price) {
            this.ticketId = ticketId;
            this.bookingId = bookingId;
            this.passengerName = passengerName;
            this.flightId = flightId;
            this.route = route;
            this.departureText = departureText;
            this.seatNumber = seatNumber;
            this.seatClass = seatClass;
            this.price = price;
        }

        public String getTicketId() { return ticketId; }
        public String getBookingId() { return bookingId; }
        public String getPassengerName() { return passengerName; }
        public String getFlightId() { return flightId; }
        public String getRoute() { return route; }
        public String getDepartureText() { return departureText; }
        public String getSeatNumber() { return seatNumber; }
        public String getSeatClass() { return seatClass; }
        public double getPrice() { return price; }
    }

    /**
     * Adapter contract backed by M3's {@code BookingManager} once merged (or a stub in PreviewApp).
     */
    public interface BookingService {
        List<BookingSummary> getBookingsFor(Passenger passenger);
        void cancelBooking(String bookingId) throws AirlineException;
        void changeSeat(String bookingId, String newSeatNumber) throws AirlineException;
        TicketSummary getTicket(String bookingId) throws AirlineException;
    }

    private static final double OVERLAY_OPEN_MS = 220.0;
    private static final double OVERLAY_CLOSE_MS = 170.0;
    private static final double STAMP_SLAM_MS = 220.0;
    private static final double STAMP_HOLD_MS = 480.0;
    private static final double BACKDROP_OPACITY = 0.58;

    private static final Color CARD_SHADOW = Color.rgb(15, 23, 42, 0.16);
    private static final Color MODAL_SHADOW = Color.rgb(0, 0, 0, 0.45);
    private static final Color VOID_RED = Color.web("#991B1B");

    private static final String ROOT_STYLE = "-fx-background-color: #0B1626;";
    private static final String CARD_STYLE =
            "-fx-background-color: #FDFBF7; -fx-background-radius: 12; "
                    + "-fx-border-color: #E2D9C2; -fx-border-radius: 12; -fx-border-width: 1.2; "
                    + "-fx-padding: 16;";
    private static final String MODAL_CARD_STYLE =
            "-fx-background-color: #FDF9F0; -fx-background-radius: 14; "
                    + "-fx-border-color: #D4AF37; -fx-border-radius: 14; -fx-border-width: 1.8; "
                    + "-fx-padding: 20;";
    private static final String PRIMARY_BTN =
            "-fx-background-color: #0F2347; -fx-text-fill: #D4AF37; -fx-font-weight: bold; "
                    + "-fx-font-size: 11.5px; -fx-background-radius: 7; -fx-padding: 7 14 7 14;";
    private static final String SECONDARY_BTN =
            "-fx-background-color: #E2E8F0; -fx-text-fill: #0F172A; -fx-font-weight: bold; "
                    + "-fx-font-size: 11.5px; -fx-background-radius: 7; -fx-padding: 7 14 7 14;";
    private static final String DANGER_BTN =
            "-fx-background-color: #FEE2E2; -fx-text-fill: #991B1B; -fx-font-weight: bold; "
                    + "-fx-font-size: 11.5px; -fx-background-radius: 7; -fx-padding: 7 14 7 14;";
    private static final String DANGER_SOLID_BTN =
            "-fx-background-color: #B91C1C; -fx-text-fill: #FFFFFF; -fx-font-weight: bold; "
                    + "-fx-font-size: 12px; -fx-background-radius: 7; -fx-padding: 8 16 8 16;";

    private static final String SEAT_CURRENT_STYLE =
            "-fx-background-color: #0F2347; -fx-text-fill: #D4AF37; -fx-font-weight: bold; "
                    + "-fx-font-size: 11px; -fx-background-radius: 7; -fx-border-color: #D4AF37; "
                    + "-fx-border-radius: 7; -fx-border-width: 1.5;";
    private static final String SEAT_SELECTED_STYLE =
            "-fx-background-color: #D4AF37; -fx-text-fill: #0F2347; -fx-font-weight: bold; "
                    + "-fx-font-size: 11px; -fx-background-radius: 7; -fx-border-color: #0F2347; "
                    + "-fx-border-radius: 7; -fx-border-width: 1.5;";
    private static final String SEAT_AVAILABLE_STYLE =
            "-fx-background-color: #FFFFFF; -fx-text-fill: #0F2347; -fx-font-weight: bold; "
                    + "-fx-font-size: 11px; -fx-background-radius: 7; -fx-border-color: #94A3B8; "
                    + "-fx-border-radius: 7; -fx-border-width: 1;";
    private static final String SEAT_OCCUPIED_STYLE =
            "-fx-background-color: #E2E8F0; -fx-text-fill: #94A3B8; -fx-font-weight: bold; "
                    + "-fx-font-size: 11px; -fx-background-radius: 7; -fx-border-color: #CBD5E1; "
                    + "-fx-border-radius: 7; -fx-border-width: 1;";

    private final BookingService bookingService;
    private final VBox contentBox = new VBox(14.0);
    private final Label titleLabel = new Label("My Bookings");
    private final Label subtitleLabel = new Label();
    private final Label statusBanner = new Label();
    private final Button addFundsBtn = new Button("+ Add Funds");
    private final Button refreshBtn = new Button("Refresh");
    private final VBox listContainer = new VBox(12.0);
    private final ScrollPane scrollPane = new ScrollPane(listContainer);
    private final StackPane modalHost = new StackPane();
    private final Rectangle modalBackdrop = new Rectangle();

    private Consumer<TicketSummary> onViewTicket;
    private Consumer<String> onTrackFlight;
    private Consumer<Double> onRequestAddFunds;
    private Runnable onWalletChanged;
    private Passenger currentPassenger;
    private boolean modalOpen = false;
    private boolean modalAnimating = false;
    private Scene attachedScene;
    private final EventHandler<KeyEvent> escFilter;

    /**
     * Creates a bookings management panel backed by the provided {@link BookingService}.
     */
    public MyBookingsPanel(BookingService bookingService) {
        this.bookingService = Objects.requireNonNull(bookingService, "BookingService cannot be null.");

        contentBox.setStyle(ROOT_STYLE);
        contentBox.setPadding(new Insets(24.0, 28.0, 24.0, 28.0));

        titleLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #F8FAFC;");
        subtitleLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #CBD5E1;");

        addFundsBtn.setStyle(
                "-fx-background-color: #D4AF37; -fx-text-fill: #0F2347; -fx-font-weight: bold; "
                        + "-fx-font-size: 11.5px; -fx-background-radius: 7; -fx-padding: 7 14 7 14;");
        addFundsBtn.setCursor(Cursor.HAND);
        addFundsBtn.setOnAction(e -> openDepositOverlay());

        refreshBtn.setStyle(PRIMARY_BTN);
        refreshBtn.setCursor(Cursor.HAND);
        refreshBtn.setOnAction(e -> refresh());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(10.0, new VBox(3.0, titleLabel, subtitleLabel), spacer, addFundsBtn, refreshBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        statusBanner.setMaxWidth(Double.MAX_VALUE);
        statusBanner.setWrapText(true);
        hideBanner();

        listContainer.setPadding(new Insets(4.0, 4.0, 12.0, 4.0));
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #0B1626; -fx-background-color: transparent;");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        contentBox.getChildren().addAll(header, statusBanner, scrollPane);

        modalBackdrop.widthProperty().bind(widthProperty());
        modalBackdrop.heightProperty().bind(heightProperty());
        modalBackdrop.setFill(Color.BLACK);
        modalBackdrop.setOpacity(0.0);
        modalBackdrop.setOnMouseClicked(e -> closeModal());

        modalHost.setVisible(false);
        modalHost.setPickOnBounds(true);

        getChildren().addAll(contentBox, modalHost);

        escFilter = event -> {
            if (event.getCode() == KeyCode.ESCAPE && modalOpen) {
                closeModal();
                event.consume();
            }
        };

        refresh();
    }

    /**
     * Sets an optional custom ticket viewer handler (e.g., animated TicketView); falls back to the built-in dialog.
     */
    public void setOnViewTicket(Consumer<TicketSummary> onViewTicket) {
        this.onViewTicket = onViewTicket;
    }

    /**
     * Sets an optional handler invoked when the user clicks "Track on Radar" on a booking card.
     */
    public void setOnTrackFlight(Consumer<String> onTrackFlight) {
        this.onTrackFlight = onTrackFlight;
    }

    /**
     * Sets an optional handler invoked when the passenger chooses an amount to add to their wallet,
     * redirecting them to the PaymentPanel instead of depositing directly.
     */
    public void setOnRequestAddFunds(Consumer<Double> onRequestAddFunds) {
        this.onRequestAddFunds = onRequestAddFunds;
    }

    /**
     * Sets an optional handler invoked after funds are deposited into the passenger's wallet.
     */
    public void setOnWalletChanged(Runnable onWalletChanged) {
        this.onWalletChanged = onWalletChanged;
    }

    public void applyTheme(Theme theme) {
        if (theme == null) return;
        contentBox.setStyle("-fx-background-color: " + theme.bg + ";");
        scrollPane.setStyle("-fx-background: " + theme.bg + "; -fx-background-color: transparent;");
        titleLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: " + theme.textPrimary + ";");
        subtitleLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: " + theme.textMuted + ";");
        addFundsBtn.setStyle("-fx-background-color: " + theme.accent + "; -fx-text-fill: " + theme.accentText
                + "; -fx-font-weight: bold; -fx-font-size: 11.5px; -fx-background-radius: 7; -fx-padding: 7 14 7 14;");
        refreshBtn.setStyle("-fx-background-color: " + theme.surfaceAlt + "; -fx-text-fill: " + theme.textPrimary
                + "; -fx-border-color: " + theme.border + "; -fx-border-radius: 7; -fx-font-weight: bold; "
                + "-fx-font-size: 11.5px; -fx-background-radius: 7; -fx-padding: 7 14 7 14;");
    }

    /**
     * Sets the active passenger whose bookings are displayed and refreshes the list.
     */
    public void setPassenger(Passenger passenger) {
        this.currentPassenger = passenger;
        hideBanner();
        refresh();
    }

    /**
     * Reloads the active passenger's bookings from {@link BookingService}.
     */
    public void refresh() {
        listContainer.getChildren().clear();

        if (currentPassenger == null) {
            addFundsBtn.setDisable(true);
            subtitleLabel.setText("Not signed in");
            Label empty = new Label("Sign in as a passenger to view, modify, or cancel bookings.");
            empty.setStyle("-fx-font-size: 13.5px; -fx-text-fill: #94A3B8; -fx-padding: 32 0 0 0;");
            listContainer.getChildren().add(empty);
            return;
        }
        addFundsBtn.setDisable(false);

        double wallet = Math.round(currentPassenger.getWalletBalance() * 100.0) / 100.0;
        subtitleLabel.setText(String.format(
                Locale.ROOT,
                "%s (%s)  ·  Wallet: $%.2f",
                safe(currentPassenger.getName()),
                safe(currentPassenger.getRole()),
                wallet));

        List<BookingSummary> items = bookingService.getBookingsFor(currentPassenger);
        if (items == null || items.isEmpty()) {
            Label empty = new Label("No bookings yet. Book a flight to see it listed here.");
            empty.setStyle("-fx-font-size: 13.5px; -fx-text-fill: #94A3B8; -fx-padding: 32 0 0 0;");
            listContainer.getChildren().add(empty);
            return;
        }

        for (BookingSummary item : items) {
            listContainer.getChildren().add(buildBookingCard(item));
        }
    }

    private VBox buildBookingCard(BookingSummary item) {
        Label bookingId = new Label(safe(item.getBookingId()));
        bookingId.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 14px; "
                + "-fx-font-weight: bold; -fx-text-fill: #0F2347;");

        Label statusBadge = new Label(safe(item.getStatus()).toUpperCase(Locale.ROOT));
        statusBadge.setStyle(statusBadgeStyle(item.getStatus()));

        Label priceLabel = new Label(String.format(Locale.ROOT, "$%.2f",
                Math.round(item.getPrice() * 100.0) / 100.0));
        priceLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);
        HBox topRow = new HBox(10.0, bookingId, statusBadge, topSpacer, priceLabel);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label routeLabel = new Label(safe(item.getRoute()) + "   (" + safe(item.getFlightId()) + ")");
        routeLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        Label metaLabel = new Label("Departure: " + safe(item.getDepartureText())
                + "   ·   Seat: " + safe(item.getSeatNumber()) + " (" + safe(item.getSeatClass()) + ")");
        metaLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");

        boolean isConfirmed = "CONFIRMED".equalsIgnoreCase(item.getStatus());
        boolean isCancelled = "CANCELLED".equalsIgnoreCase(item.getStatus());
        boolean locked = !isCancelled && !item.isModifiable();

        if (locked) {
            Label lockPill = new Label(lockPillText(item.getModificationLockReason()));
            lockPill.setStyle("-fx-background-color: #FEF3C7; -fx-text-fill: #92400E; "
                    + "-fx-font-size: 10px; -fx-font-weight: bold; -fx-background-radius: 999; "
                    + "-fx-padding: 3 9 3 9;");
            topRow.getChildren().add(2, lockPill);
        }

        Button ticketBtn = new Button("View Ticket");
        ticketBtn.setStyle(PRIMARY_BTN);
        ticketBtn.setCursor(Cursor.HAND);
        ticketBtn.setDisable(!isConfirmed);
        ticketBtn.setOnAction(e -> handleViewTicket(item.getBookingId()));

        Button seatBtn = new Button("Change Seat");
        seatBtn.setStyle(SECONDARY_BTN);
        seatBtn.setCursor(Cursor.HAND);
        seatBtn.setDisable(isCancelled || locked);
        if (locked) {
            seatBtn.setTooltip(new Tooltip(item.getModificationLockReason()));
        }
        seatBtn.setOnAction(e -> openChangeSeatOverlay(item));

        Button cancelBtn = new Button("Cancel Booking");
        cancelBtn.setStyle(DANGER_BTN);
        cancelBtn.setCursor(Cursor.HAND);
        cancelBtn.setDisable(isCancelled || locked);
        if (locked) {
            cancelBtn.setTooltip(new Tooltip(item.getModificationLockReason()));
        }
        cancelBtn.setOnAction(e -> openCancelBookingOverlay(item));

        HBox actions = new HBox(10.0, ticketBtn, seatBtn, cancelBtn);
        if (onTrackFlight != null && !isCancelled) {
            Button trackBtn = new Button("✈ Track on Radar");
            trackBtn.setStyle(
                    "-fx-background-color: #DBEAFE; -fx-text-fill: #1E3A8A; -fx-font-weight: bold; "
                            + "-fx-font-size: 11.5px; -fx-background-radius: 7; -fx-padding: 7 12 7 12;");
            trackBtn.setCursor(Cursor.HAND);
            trackBtn.setOnAction(e -> onTrackFlight.accept(item.getFlightId()));
            actions.getChildren().add(trackBtn);
        }
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.setPadding(new Insets(4.0, 0.0, 0.0, 0.0));

        VBox card = new VBox(7.0, topRow, routeLabel, metaLabel);
        if (locked) {
            Label lockNote = new Label("\uD83D\uDD12 " + item.getModificationLockReason());
            lockNote.setWrapText(true);
            lockNote.setStyle("-fx-font-size: 11px; -fx-text-fill: #92400E; -fx-font-weight: bold;");
            card.getChildren().add(lockNote);
        }
        card.getChildren().add(actions);
        card.setStyle(CARD_STYLE);
        card.setEffect(new DropShadow(12.0, 0.0, 4.0, CARD_SHADOW));
        return card;
    }

    private static String lockPillText(String reason) {
        if (reason == null) return "LOCKED";
        String lower = reason.toLowerCase(Locale.ROOT);
        if (lower.contains("arrived") || lower.contains("landed")) return "ARRIVED";
        if (lower.contains("departed") || lower.contains("on board") || lower.contains("in air")) return "\u2708 IN AIR";
        return "CHECK-IN CLOSED";
    }

    private void handleViewTicket(String bookingId) {
        hideBanner();
        try {
            TicketSummary ticket = bookingService.getTicket(bookingId);
            if (onViewTicket != null) {
                onViewTicket.accept(ticket);
            } else {
                showTicketDialog(ticket);
            }
        } catch (AirlineException | InvalidInputException ex) {
            showError(ex.getMessage());
        }
    }

    // ---------- Custom Animated Wallet Top-Up Overlay ----------

    private void openDepositOverlay() {
        if (currentPassenger == null || modalOpen || modalAnimating) {
            return;
        }
        hideBanner();

        VBox card = new VBox(14.0);
        card.setMinWidth(390.0);
        card.setPrefWidth(390.0);
        card.setMaxWidth(390.0);
        card.setMaxHeight(USE_PREF_SIZE);
        card.setStyle(MODAL_CARD_STYLE);
        card.setEffect(new DropShadow(26.0, 0.0, 12.0, MODAL_SHADOW));
        card.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);

        Label title = new Label("Add Wallet Funds");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        Label closeX = new Label("✕");
        closeX.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        closeX.setCursor(Cursor.HAND);
        closeX.setOnMouseClicked(e -> closeModal());

        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);
        HBox header = new HBox(10.0, title, hSpacer, closeX);
        header.setAlignment(Pos.CENTER_LEFT);

        double curBal = Math.round(currentPassenger.getWalletBalance() * 100.0) / 100.0;
        Label balMeta = new Label(String.format(Locale.ROOT, "Current Balance: $%.2f USD", curBal));
        balMeta.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #334155;");

        TextField amountField = new TextField();
        amountField.setPromptText("Enter amount (e.g. 250.00)");
        amountField.setStyle(
                "-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; -fx-border-radius: 7; "
                        + "-fx-background-radius: 7; -fx-padding: 8 10 8 10; -fx-font-size: 13px;");

        HBox presets = new HBox(
                8.0,
                depositPreset("+$100", "100", amountField),
                depositPreset("+$250", "250", amountField),
                depositPreset("+$500", "500", amountField),
                depositPreset("+$1000", "1000", amountField));
        presets.setAlignment(Pos.CENTER_LEFT);

        Label inlineErr = new Label();
        inlineErr.setStyle("-fx-font-size: 11px; -fx-text-fill: #991B1B; -fx-font-weight: bold;");
        inlineErr.setVisible(false);
        inlineErr.setManaged(false);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle(SECONDARY_BTN);
        cancelBtn.setCursor(Cursor.HAND);
        cancelBtn.setOnAction(e -> closeModal());

        Button depositBtn = new Button(onRequestAddFunds != null ? "Proceed to Payment \u2192" : "Deposit Funds");
        depositBtn.setStyle(PRIMARY_BTN);
        depositBtn.setCursor(Cursor.HAND);

        Runnable submit = () -> {
            try {
                double amount = Double.parseDouble(amountField.getText() == null ? "" : amountField.getText().trim());
                if (!Double.isFinite(amount) || amount <= 0.0) {
                    throw new InvalidInputException("Please enter a valid positive amount.");
                }
                if (onRequestAddFunds != null) {
                    closeModal();
                    onRequestAddFunds.accept(amount);
                } else {
                    currentPassenger.deposit(amount);
                    closeModal();
                    showSuccess(String.format(Locale.ROOT, "Deposited $%.2f into your wallet.", amount));
                    refresh();
                    if (onWalletChanged != null) {
                        onWalletChanged.run();
                    }
                }
            } catch (RuntimeException ex) {
                inlineErr.setText(ex instanceof NumberFormatException
                        ? "Please enter a valid positive number."
                        : ex.getMessage());
                inlineErr.setVisible(true);
                inlineErr.setManaged(true);
            }
        };
        depositBtn.setOnAction(e -> submit.run());
        amountField.setOnAction(e -> submit.run());

        Region fSpacer = new Region();
        HBox.setHgrow(fSpacer, Priority.ALWAYS);
        HBox footer = new HBox(10.0, fSpacer, cancelBtn, depositBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        card.getChildren().addAll(header, balMeta, presets, amountField, inlineErr, footer);
        openModalCard(card);
    }

    private static Button depositPreset(String label, String value, TextField target) {
        Button btn = new Button(label);
        btn.setStyle(
                "-fx-background-color: #EFE8D6; -fx-text-fill: #0F2347; -fx-font-weight: bold; "
                        + "-fx-font-size: 11px; -fx-background-radius: 6; -fx-padding: 5 10 5 10;");
        btn.setCursor(Cursor.HAND);
        btn.setOnAction(e -> target.setText(value));
        return btn;
    }

    // ---------- Custom Animated Change Seat Cabin Overlay ----------

    private void openChangeSeatOverlay(BookingSummary item) {
        if (modalOpen || modalAnimating) {
            return;
        }
        if (!item.isModifiable()) {
            showError(item.getModificationLockReason());
            return;
        }
        hideBanner();

        String currentSeat = safe(item.getSeatNumber()).toUpperCase(Locale.ROOT);
        Set<String> availableSet = new LinkedHashSet<>();
        for (String s : item.getAvailableSeats()) {
            if (s != null && !s.isBlank()) {
                availableSet.add(s.trim().toUpperCase(Locale.ROOT));
            }
        }

        // Determine rows to display in the mini cabin cross-section
        TreeSet<Integer> rows = new TreeSet<>();
        int curRow = parseRow(currentSeat);
        if (curRow > 0) {
            rows.add(curRow);
        }
        for (String s : availableSet) {
            int r = parseRow(s);
            if (r > 0) {
                rows.add(r);
            }
        }
        if (rows.isEmpty()) {
            rows.add(1);
            rows.add(2);
            rows.add(3);
        }

        String[] colsLeft = {"A", "B"};
        String[] colsRight = {"C", "D"};

        VBox card = new VBox(14.0);
        card.setMinWidth(450.0);
        card.setPrefWidth(450.0);
        card.setMaxWidth(450.0);
        card.setMaxHeight(USE_PREF_SIZE);
        card.setStyle(MODAL_CARD_STYLE);
        card.setEffect(new DropShadow(26.0, 0.0, 12.0, MODAL_SHADOW));
        card.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);

        Label title = new Label("Change Seat");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        Label closeX = new Label("✕");
        closeX.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        closeX.setCursor(Cursor.HAND);
        closeX.setOnMouseClicked(e -> closeModal());

        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);
        HBox header = new HBox(10.0, title, hSpacer, closeX);
        header.setAlignment(Pos.CENTER_LEFT);

        Label routeMeta = new Label(safe(item.getBookingId()) + "  ·  "
                + safe(item.getRoute()) + " (" + safe(item.getFlightId()) + ")");
        routeMeta.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");

        Label swapBadge = new Label("Current: " + currentSeat + "   →   Select a new seat");
        swapBadge.setStyle(
                "-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #0F2347; "
                        + "-fx-background-color: #EFE8D6; -fx-background-radius: 8; -fx-padding: 7 12 7 12;");
        swapBadge.setMaxWidth(Double.MAX_VALUE);
        swapBadge.setAlignment(Pos.CENTER);

        final String[] selectedSeat = {null};
        final Button[] selectedBtnRef = {null};

        Button confirmBtn = new Button("Confirm Seat Change");
        confirmBtn.setStyle(PRIMARY_BTN);
        confirmBtn.setCursor(Cursor.HAND);
        confirmBtn.setDisable(true);

        GridPane cabin = new GridPane();
        cabin.setHgap(8.0);
        cabin.setVgap(8.0);
        cabin.setAlignment(Pos.CENTER);
        cabin.setPadding(new Insets(12.0, 14.0, 12.0, 14.0));
        cabin.setStyle(
                "-fx-background-color: #F4EFE2; -fx-background-radius: 12; "
                        + "-fx-border-color: #E2D9C2; -fx-border-radius: 12;");

        int gridRow = 0;
        for (int r : rows) {
            Label rowNum = new Label("Row " + r);
            rowNum.setStyle("-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
            cabin.add(rowNum, 0, gridRow);

            int colIdx = 1;
            for (String letter : colsLeft) {
                String seatCode = r + letter;
                cabin.add(buildSeatTile(seatCode, currentSeat, availableSet.contains(seatCode),
                        selectedSeat, selectedBtnRef, swapBadge, confirmBtn), colIdx++, gridRow);
            }

            Region aisle = new Region();
            aisle.setMinWidth(22.0);
            cabin.add(aisle, colIdx++, gridRow);

            for (String letter : colsRight) {
                String seatCode = r + letter;
                cabin.add(buildSeatTile(seatCode, currentSeat, availableSet.contains(seatCode),
                        selectedSeat, selectedBtnRef, swapBadge, confirmBtn), colIdx++, gridRow);
            }
            gridRow++;
        }

        HBox legend = new HBox(
                14.0,
                seatLegendDot("#0F2347", "Current"),
                seatLegendDot("#D4AF37", "Selected"),
                seatLegendDot("#FFFFFF", "Available"),
                seatLegendDot("#CBD5E1", "Occupied"));
        legend.setAlignment(Pos.CENTER);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle(SECONDARY_BTN);
        cancelBtn.setCursor(Cursor.HAND);
        cancelBtn.setOnAction(e -> closeModal());

        confirmBtn.setOnAction(e -> {
            if (selectedSeat[0] == null) {
                return;
            }
            try {
                bookingService.changeSeat(item.getBookingId(), selectedSeat[0]);
                closeModal();
                showSuccess("Seat updated from " + currentSeat + " to " + selectedSeat[0]
                        + " for booking " + item.getBookingId() + ".");
                refresh();
            } catch (AirlineException | InvalidInputException ex) {
                closeModal();
                showError(ex.getMessage());
            }
        });

        Region btnSpacer = new Region();
        HBox.setHgrow(btnSpacer, Priority.ALWAYS);
        HBox footer = new HBox(10.0, btnSpacer, cancelBtn, confirmBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        card.getChildren().addAll(header, routeMeta, swapBadge, cabin, legend, footer);
        openModalCard(card);
    }

    private Button buildSeatTile(
            String seatCode,
            String currentSeat,
            boolean available,
            String[] selectedSeat,
            Button[] selectedBtnRef,
            Label swapBadge,
            Button confirmBtn) {
        Button tile = new Button(seatCode);
        tile.setMinSize(54.0, 34.0);
        tile.setPrefSize(54.0, 34.0);

        if (seatCode.equalsIgnoreCase(currentSeat)) {
            tile.setStyle(SEAT_CURRENT_STYLE);
            tile.setDisable(true);
            tile.setOpacity(1.0);
        } else if (available) {
            tile.setStyle(SEAT_AVAILABLE_STYLE);
            tile.setCursor(Cursor.HAND);
            tile.setOnMouseEntered(e -> {
                if (!seatCode.equals(selectedSeat[0])) {
                    tile.setScaleX(1.08);
                    tile.setScaleY(1.08);
                }
            });
            tile.setOnMouseExited(e -> {
                tile.setScaleX(1.0);
                tile.setScaleY(1.0);
            });
            tile.setOnAction(e -> {
                if (selectedBtnRef[0] != null) {
                    selectedBtnRef[0].setStyle(SEAT_AVAILABLE_STYLE);
                }
                selectedSeat[0] = seatCode;
                selectedBtnRef[0] = tile;
                tile.setStyle(SEAT_SELECTED_STYLE);
                swapBadge.setText("Swap:  " + currentSeat + "   →   " + seatCode);
                confirmBtn.setDisable(false);

                ScaleTransition pop = new ScaleTransition(Duration.millis(140.0), swapBadge);
                pop.setFromX(0.95);
                pop.setFromY(0.95);
                pop.setToX(1.0);
                pop.setToY(1.0);
                pop.play();
            });
        } else {
            tile.setStyle(SEAT_OCCUPIED_STYLE);
            tile.setDisable(true);
        }
        return tile;
    }

    // ---------- Custom Animated Cancel Booking Overlay with Void Stamp ----------

    private void openCancelBookingOverlay(BookingSummary item) {
        if (modalOpen || modalAnimating) {
            return;
        }
        if (!item.isModifiable()) {
            showError(item.getModificationLockReason());
            return;
        }
        hideBanner();

        VBox card = new VBox(14.0);
        card.setMinWidth(420.0);
        card.setPrefWidth(420.0);
        card.setMaxWidth(420.0);
        card.setMaxHeight(USE_PREF_SIZE);
        card.setStyle(MODAL_CARD_STYLE);
        card.setEffect(new DropShadow(26.0, 0.0, 12.0, MODAL_SHADOW));
        card.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);

        Label title = new Label("Cancel Booking");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #991B1B;");

        Label closeX = new Label("✕");
        closeX.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        closeX.setCursor(Cursor.HAND);
        closeX.setOnMouseClicked(e -> closeModal());

        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);
        HBox header = new HBox(10.0, title, hSpacer, closeX);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox summaryBox = new VBox(6.0);
        summaryBox.setStyle(
                "-fx-background-color: #F4EFE2; -fx-background-radius: 10; "
                        + "-fx-border-color: #E2D9C2; -fx-border-radius: 10; -fx-padding: 14;");

        Label sumRoute = new Label(safe(item.getRoute()) + "  (" + safe(item.getFlightId()) + ")");
        sumRoute.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");

        summaryBox.getChildren().addAll(
                sumRoute,
                ticketRow("Booking ID", safe(item.getBookingId())),
                ticketRow("Seat", safe(item.getSeatNumber()) + " (" + safe(item.getSeatClass()) + ")"),
                ticketRow("Fare", String.format(Locale.ROOT, "$%.2f", Math.round(item.getPrice() * 100.0) / 100.0))
        );

        Group cancelledStamp = buildCancelledStamp();
        cancelledStamp.setOpacity(0.0);
        cancelledStamp.setVisible(false);

        StackPane summaryStack = new StackPane(summaryBox, cancelledStamp);

        boolean isConfirmedBooking = "CONFIRMED".equalsIgnoreCase(item.getStatus());
        String refundText = isConfirmedBooking
                ? String.format(Locale.ROOT, " A full refund of $%.2f will be credited to your wallet.",
                        Math.round(item.getPrice() * 100.0) / 100.0)
                : "";
        Label warningNote = new Label("Seat " + safe(item.getSeatNumber())
                + " will be released immediately and this booking will be marked CANCELLED."
                + refundText
                + " Press and hold the button below to confirm.");
        warningNote.setWrapText(true);
        warningNote.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569;");

        Button keepBtn = new Button("Keep Booking");
        keepBtn.setStyle(SECONDARY_BTN);
        keepBtn.setCursor(Cursor.HAND);
        keepBtn.setOnAction(e -> closeModal());

        StackPane holdToCancelBtn = buildHoldToCancelButton(keepBtn, () -> {
            if (modalAnimating) {
                return;
            }
            try {
                bookingService.cancelBooking(item.getBookingId());
            } catch (AirlineException | InvalidInputException ex) {
                closeModal();
                showError(ex.getMessage());
                return;
            }

            modalAnimating = true;
            keepBtn.setDisable(true);

            cancelledStamp.setVisible(true);
            cancelledStamp.setScaleX(1.9);
            cancelledStamp.setScaleY(1.9);
            cancelledStamp.setOpacity(0.0);

            ScaleTransition slam = new ScaleTransition(Duration.millis(STAMP_SLAM_MS), cancelledStamp);
            slam.setFromX(1.9);
            slam.setFromY(1.9);
            slam.setToX(1.0);
            slam.setToY(1.0);
            slam.setInterpolator(Interpolator.EASE_OUT);

            FadeTransition fade = new FadeTransition(Duration.millis(STAMP_SLAM_MS), cancelledStamp);
            fade.setFromValue(0.0);
            fade.setToValue(0.92);

            SequentialTransition seq = new SequentialTransition(
                    new ParallelTransition(slam, fade),
                    new PauseTransition(Duration.millis(STAMP_HOLD_MS)));
            seq.setOnFinished(ev -> {
                modalAnimating = false;
                closeModal();
                String refundMsg = isConfirmedBooking
                        ? String.format(Locale.ROOT, " and $%.2f refunded to your wallet.",
                                Math.round(item.getPrice() * 100.0) / 100.0)
                        : ".";
                showSuccess("Booking " + item.getBookingId() + " cancelled, seat "
                        + safe(item.getSeatNumber()) + " released" + refundMsg);
                refresh();
                if (onWalletChanged != null) {
                    onWalletChanged.run();
                }
            });
            seq.play();
        });

        Region fSpacer = new Region();
        HBox.setHgrow(fSpacer, Priority.ALWAYS);
        HBox footer = new HBox(10.0, fSpacer, keepBtn, holdToCancelBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        card.getChildren().addAll(header, summaryStack, warningNote, footer);
        openModalCard(card);
    }

    /**
     * Interactive hold-to-confirm pill: press and hold for ~1.1s to fill the crimson bar and trigger cancellation.
     * Releasing early smoothly rewinds so accidental clicks never cancel a booking.
     */
    private StackPane buildHoldToCancelButton(Button keepBtn, Runnable onConfirmed) {
        final double btnW = 205.0;
        final double btnH = 38.0;
        final double holdMs = 1100.0;

        StackPane holder = new StackPane();
        holder.setMinSize(btnW, btnH);
        holder.setPrefSize(btnW, btnH);
        holder.setMaxSize(btnW, btnH);
        holder.setCursor(Cursor.HAND);
        holder.setStyle(
                "-fx-background-color: #FEE2E2; -fx-background-radius: 9; "
                        + "-fx-border-color: #DC2626; -fx-border-radius: 9; -fx-border-width: 1.4;");

        Rectangle fillBar = new Rectangle(0.0, btnH);
        fillBar.setFill(Color.web("#B91C1C"));
        StackPane.setAlignment(fillBar, Pos.CENTER_LEFT);

        Rectangle outerClip = new Rectangle(btnW, btnH);
        outerClip.setArcWidth(16.0);
        outerClip.setArcHeight(16.0);

        StackPane fillLayer = new StackPane(fillBar);
        fillLayer.setMinSize(btnW, btnH);
        fillLayer.setPrefSize(btnW, btnH);
        fillLayer.setMaxSize(btnW, btnH);
        fillLayer.setClip(outerClip);
        fillLayer.setMouseTransparent(true);

        Label baseText = new Label("Hold to Cancel");
        baseText.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #991B1B;");
        baseText.setMouseTransparent(true);

        Label whiteText = new Label("Hold to Cancel");
        whiteText.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");
        whiteText.setMouseTransparent(true);

        // Clip white text to the exact moving fill width for a seamless color-invert sweep
        Rectangle textClip = new Rectangle(0.0, btnH);
        StackPane whiteTextLayer = new StackPane(whiteText);
        whiteTextLayer.setMinSize(btnW, btnH);
        whiteTextLayer.setPrefSize(btnW, btnH);
        whiteTextLayer.setMaxSize(btnW, btnH);
        whiteTextLayer.setClip(textClip);
        whiteTextLayer.setMouseTransparent(true);

        holder.getChildren().addAll(fillLayer, baseText, whiteTextLayer);

        DoubleProperty progress = new SimpleDoubleProperty(0.0);
        progress.addListener((obs, oldV, newV) -> {
            double p = Math.max(0.0, Math.min(1.0, newV.doubleValue()));
            double w = p * btnW;
            fillBar.setWidth(w);
            textClip.setWidth(w);
            if (p <= 0.01) {
                baseText.setText("Hold to Cancel");
                whiteText.setText("Hold to Cancel");
            } else if (p < 0.99) {
                String txt = "Keep Holding\u2026 " + (int) Math.round(p * 100.0) + "%";
                baseText.setText(txt);
                whiteText.setText(txt);
            } else {
                baseText.setText("Cancelling\u2026");
                whiteText.setText("Cancelling\u2026");
            }
        });

        final Timeline[] activeAnim = new Timeline[1];
        final boolean[] triggered = {false};

        Runnable rewind = () -> {
            if (triggered[0]) return;
            if (activeAnim[0] != null) activeAnim[0].stop();
            ScaleTransition scaleBack = new ScaleTransition(Duration.millis(140.0), holder);
            scaleBack.setToX(1.0);
            scaleBack.setToY(1.0);
            scaleBack.play();

            double cur = progress.get();
            if (cur <= 0.0) return;
            Timeline back = new Timeline(new KeyFrame(
                    Duration.millis(Math.max(90.0, cur * 220.0)),
                    new KeyValue(progress, 0.0, Interpolator.EASE_OUT)));
            activeAnim[0] = back;
            back.play();
        };

        holder.setOnMousePressed(e -> {
            if (triggered[0] || modalAnimating || !e.isPrimaryButtonDown()) return;
            if (activeAnim[0] != null) activeAnim[0].stop();

            ScaleTransition pressScale = new ScaleTransition(Duration.millis(120.0), holder);
            pressScale.setToX(0.97);
            pressScale.setToY(0.97);
            pressScale.play();

            double remaining = Math.max(80.0, (1.0 - progress.get()) * holdMs);
            Timeline fill = new Timeline(new KeyFrame(
                    Duration.millis(remaining),
                    new KeyValue(progress, 1.0, Interpolator.LINEAR)));
            fill.setOnFinished(ev -> {
                if (triggered[0]) return;
                triggered[0] = true;
                holder.setDisable(true);
                keepBtn.setDisable(true);
                ScaleTransition pop = new ScaleTransition(Duration.millis(110.0), holder);
                pop.setToX(1.03);
                pop.setToY(1.03);
                pop.setAutoReverse(true);
                pop.setCycleCount(2);
                pop.setOnFinished(done -> onConfirmed.run());
                pop.play();
            });
            activeAnim[0] = fill;
            fill.play();
        });

        holder.setOnMouseReleased(e -> rewind.run());
        holder.setOnMouseExited(e -> rewind.run());

        return holder;
    }

    private void openModalCard(VBox card) {
        modalOpen = true;
        modalAnimating = true;
        modalHost.getChildren().setAll(modalBackdrop, card);
        modalHost.setVisible(true);
        attachEscFilter();

        modalBackdrop.setOpacity(0.0);
        card.setOpacity(0.0);
        card.setTranslateY(36.0);
        card.setScaleX(0.92);
        card.setScaleY(0.92);

        FadeTransition bgIn = new FadeTransition(Duration.millis(OVERLAY_OPEN_MS), modalBackdrop);
        bgIn.setFromValue(0.0);
        bgIn.setToValue(BACKDROP_OPACITY);

        FadeTransition cardFade = new FadeTransition(Duration.millis(OVERLAY_OPEN_MS), card);
        cardFade.setFromValue(0.0);
        cardFade.setToValue(1.0);

        TranslateTransition slide = new TranslateTransition(Duration.millis(OVERLAY_OPEN_MS), card);
        slide.setFromY(36.0);
        slide.setToY(0.0);
        slide.setInterpolator(Interpolator.EASE_OUT);

        ScaleTransition scale = new ScaleTransition(Duration.millis(OVERLAY_OPEN_MS), card);
        scale.setFromX(0.92);
        scale.setFromY(0.92);
        scale.setToX(1.0);
        scale.setToY(1.0);
        scale.setInterpolator(Interpolator.EASE_OUT);

        ParallelTransition openAnim = new ParallelTransition(bgIn, cardFade, slide, scale);
        openAnim.setOnFinished(e -> modalAnimating = false);
        openAnim.play();
    }

    private void closeModal() {
        if (!modalOpen || modalAnimating) {
            return;
        }
        modalAnimating = true;
        detachEscFilter();

        FadeTransition bgOut = new FadeTransition(Duration.millis(OVERLAY_CLOSE_MS), modalBackdrop);
        bgOut.setFromValue(modalBackdrop.getOpacity());
        bgOut.setToValue(0.0);

        FadeTransition hostOut = new FadeTransition(Duration.millis(OVERLAY_CLOSE_MS), modalHost);
        hostOut.setFromValue(1.0);
        hostOut.setToValue(0.0);

        ParallelTransition closeAnim = new ParallelTransition(bgOut, hostOut);
        closeAnim.setOnFinished(e -> {
            modalHost.setVisible(false);
            modalHost.setOpacity(1.0);
            modalHost.getChildren().clear();
            modalOpen = false;
            modalAnimating = false;
        });
        closeAnim.play();
    }

    private void attachEscFilter() {
        Scene scene = getScene();
        if (scene != null && attachedScene != scene) {
            detachEscFilter();
            scene.addEventFilter(KeyEvent.KEY_PRESSED, escFilter);
            attachedScene = scene;
        }
    }

    private void detachEscFilter() {
        if (attachedScene != null) {
            attachedScene.removeEventFilter(KeyEvent.KEY_PRESSED, escFilter);
            attachedScene = null;
        }
    }

    private static Group buildCancelledStamp() {
        Rectangle box = new Rectangle(164.0, 48.0, Color.rgb(254, 226, 226, 0.85));
        box.setArcWidth(8.0);
        box.setArcHeight(8.0);
        box.setStroke(VOID_RED);
        box.setStrokeWidth(2.6);

        Label text = new Label("C A N C E L L E D");
        text.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #991B1B;");

        StackPane stack = new StackPane(box, text);
        Group g = new Group(stack);
        g.setRotate(-11.0);
        g.setMouseTransparent(true);
        return g;
    }

    private static HBox seatLegendDot(String hex, String labelText) {
        Circle dot = new Circle(5.0, Color.web(hex));
        dot.setStroke(Color.web("#64748B"));
        dot.setStrokeWidth(0.8);
        Label label = new Label(labelText);
        label.setStyle("-fx-font-size: 10.5px; -fx-text-fill: #475569;");
        HBox item = new HBox(4.0, dot, label);
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }

    private static int parseRow(String seatCode) {
        if (seatCode == null) {
            return -1;
        }
        String digits = seatCode.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return -1;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void showTicketDialog(TicketSummary ticket) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Boarding Pass — " + safe(ticket.getTicketId()));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox pass = new VBox(10.0);
        pass.setPrefWidth(420.0);
        pass.setStyle(
                "-fx-background-color: #FDF9F0; -fx-background-radius: 12; "
                        + "-fx-border-color: #D4AF37; -fx-border-radius: 12; -fx-border-width: 2; "
                        + "-fx-padding: 18;");

        HBox banner = new HBox();
        banner.setStyle("-fx-background-color: #0F2347; -fx-background-radius: 8; -fx-padding: 10 14 10 14;");
        Label passTitle = new Label("BOARDING PASS");
        passTitle.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label ticketId = new Label(safe(ticket.getTicketId()));
        ticketId.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 13px; "
                + "-fx-font-weight: bold; -fx-text-fill: #FFFFFF;");
        banner.getChildren().addAll(passTitle, sp, ticketId);

        Label route = new Label(safe(ticket.getRoute()));
        route.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");

        pass.getChildren().addAll(
                banner,
                route,
                ticketRow("Passenger", safe(ticket.getPassengerName())),
                ticketRow("Booking ID", safe(ticket.getBookingId())),
                ticketRow("Flight", safe(ticket.getFlightId())),
                ticketRow("Departure", safe(ticket.getDepartureText())),
                ticketRow("Seat", safe(ticket.getSeatNumber()) + " (" + safe(ticket.getSeatClass()) + ")"),
                ticketRow("Paid", String.format(Locale.ROOT, "$%.2f",
                        Math.round(ticket.getPrice() * 100.0) / 100.0))
        );

        dialog.getDialogPane().setContent(pass);
        dialog.showAndWait();
    }

    private static HBox ticketRow(String k, String v) {
        Label key = new Label(k);
        key.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748B;");
        Label val = new Label(v);
        val.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        return new HBox(10.0, key, sp, val);
    }

    private static String statusBadgeStyle(String status) {
        if ("CONFIRMED".equalsIgnoreCase(status)) {
            return "-fx-background-color: #DCFCE7; -fx-text-fill: #166534; -fx-font-size: 10.5px; "
                    + "-fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 2 8 2 8;";
        }
        if ("CANCELLED".equalsIgnoreCase(status)) {
            return "-fx-background-color: #FEE2E2; -fx-text-fill: #991B1B; -fx-font-size: 10.5px; "
                    + "-fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 2 8 2 8;";
        }
        return "-fx-background-color: #FEF3C7; -fx-text-fill: #92400E; -fx-font-size: 10.5px; "
                + "-fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 2 8 2 8;";
    }

    private void showError(String message) {
        statusBanner.setText(message == null || message.isBlank() ? "Action failed." : message);
        statusBanner.setStyle(
                "-fx-background-color: #FEE2E2; -fx-text-fill: #991B1B; -fx-background-radius: 7; "
                        + "-fx-padding: 8 12 8 12; -fx-font-size: 12px;");
        statusBanner.setVisible(true);
        statusBanner.setManaged(true);
    }

    private void showSuccess(String message) {
        statusBanner.setText(message);
        statusBanner.setStyle(
                "-fx-background-color: #DCFCE7; -fx-text-fill: #166534; -fx-background-radius: 7; "
                        + "-fx-padding: 8 12 8 12; -fx-font-size: 12px;");
        statusBanner.setVisible(true);
        statusBanner.setManaged(true);
    }

    private void hideBanner() {
        statusBanner.setVisible(false);
        statusBanner.setManaged(false);
    }

    private static String safe(String text) {
        return (text == null || text.isBlank()) ? "-" : text.trim();
    }
}
