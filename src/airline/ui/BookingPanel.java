package airline.ui;

import airline.booking.Booking;
import airline.booking.BookingManager;
import airline.booking.BusinessSeat;
import airline.booking.FirstClassSeat;
import airline.booking.Seat;
import airline.booking.SeatMap;
import airline.flights.Flight;
import airline.payment.PricingService;
import airline.users.Passenger;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Consumer;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.util.Duration;

/**
 * Module 3 seat-selection and booking panel displaying a cinema-style cabin map.
 * Available seats render in darker, rich tones by cabin class; unavailable seats render in lighter pale tones.
 */
public class BookingPanel extends StackPane {

    private static final DateTimeFormatter WHEN_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    private static final String ROOT_STYLE = "-fx-background-color: #0B1626;";
    private static final String CABIN_CARD_STYLE =
            "-fx-background-color: #F4EFE2; -fx-background-radius: 14; "
                    + "-fx-border-color: #E2D9C2; -fx-border-radius: 14; -fx-border-width: 1.4; "
                    + "-fx-padding: 20;";
    private static final String SUMMARY_CARD_STYLE =
            "-fx-background-color: #FDFBF7; -fx-background-radius: 14; "
                    + "-fx-border-color: #D4AF37; -fx-border-radius: 14; -fx-border-width: 1.6; "
                    + "-fx-padding: 20;";
    private static final String PRIMARY_BTN =
            "-fx-background-color: #0F2347; -fx-text-fill: #D4AF37; -fx-font-weight: bold; "
                    + "-fx-font-size: 13px; -fx-background-radius: 8; -fx-padding: 11 18 11 18;";
    private static final String BACK_BTN =
            "-fx-background-color: #13233A; -fx-text-fill: #F8FAFC; -fx-font-weight: bold; "
                    + "-fx-font-size: 12px; -fx-background-radius: 7; -fx-border-color: #2A4365; "
                    + "-fx-border-radius: 7; -fx-padding: 7 14 7 14;";

    // Seat colors: available = DARKER rich colors, unavailable = LIGHTER muted colors
    private static final String ECON_BACK = "#152B4A";
    private static final String ECON_CUSHION = "#0E1F38";
    private static final String ECON_ARM = "#264166";
    private static final String ECON_BORDER = "#3E5C82";

    private static final String BIZ_BACK = "#0F3B4C";
    private static final String BIZ_CUSHION = "#092836";
    private static final String BIZ_ARM = "#1D566C";
    private static final String BIZ_BORDER = "#4A8DA6";

    private static final String FIRST_BACK = "#4C1A24";
    private static final String FIRST_CUSHION = "#351018";
    private static final String FIRST_ARM = "#6B2634";
    private static final String FIRST_BORDER = "#D4AF37";

    private static final String UNAVAIL_BACK = "#DCE3EC";
    private static final String UNAVAIL_CUSHION = "#EEF2F6";
    private static final String UNAVAIL_ARM = "#E2E8F0";
    private static final String UNAVAIL_BORDER = "#CBD5E1";

    private static final String SELECTED_BACK = "#D4AF37";
    private static final String SELECTED_CUSHION = "#B89320";
    private static final String SELECTED_ARM = "#E6C766";
    private static final String SELECTED_BORDER = "#0F2347";

    private static final double HOVER_MS = 110.0;
    private static final double SELECT_POP_MS = 150.0;
    private static final Color CARD_SHADOW = Color.rgb(15, 23, 42, 0.28);
    private static final Color SELECTED_GLOW = Color.rgb(212, 175, 55, 0.55);

    private final BookingManager bookingManager;
    private final PricingService pricingService;

    private final Button backBtn = new Button("← Back");
    private final Label titleLabel = new Label("Select Your Seat");
    private final Label subtitleLabel = new Label("Choose a flight to preview the cinema-style cabin seat map.");
    private final VBox cabinRowsBox = new VBox(8.0);
    private final Label availabilityLabel = new Label("-");

    // Summary sidebar fields
    private final Label flightRouteLabel = new Label("-");
    private final Label flightMetaLabel = new Label("-");
    private final Label selectedSeatLabel = new Label("No seat selected");
    private final Label selectedClassLabel = new Label("-");
    private final VBox servicesBox = new VBox(4.0);
    private final Label priceEstimateLabel = new Label("$0.00");
    private final Label passengerMetaLabel = new Label("-");
    private final Button reserveBtn = new Button("Reserve & Proceed to Payment");

    private final Map<String, StackPane> seatNodes = new HashMap<>();

    private Flight currentFlight;
    private Passenger currentPassenger;
    private Seat selectedSeat;
    private Consumer<Booking> onProceedToPayment;
    private Runnable onBack;

    /**
     * Creates a booking panel using the default {@link PricingService}.
     */
    public BookingPanel(BookingManager bookingManager) {
        this(bookingManager, new PricingService());
    }

    /**
     * Creates a booking panel backed by {@code bookingManager} and {@code pricingService}.
     */
    public BookingPanel(BookingManager bookingManager, PricingService pricingService) {
        this.bookingManager = Objects.requireNonNull(bookingManager, "BookingManager cannot be null.");
        this.pricingService = pricingService == null ? new PricingService() : pricingService;

        setStyle(ROOT_STYLE);
        loadSharedStylesheet();

        VBox root = new VBox(16.0);
        root.setPadding(new Insets(22.0, 26.0, 22.0, 26.0));

        backBtn.setStyle(BACK_BTN);
        backBtn.setCursor(Cursor.HAND);
        backBtn.setVisible(false);
        backBtn.setManaged(false);
        backBtn.setOnAction(e -> {
            if (onBack != null) {
                onBack.run();
            }
        });

        titleLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #F8FAFC;");
        subtitleLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #CBD5E1;");

        availabilityLabel.setStyle(
                "-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #0F2347; "
                        + "-fx-background-color: #E6C766; -fx-background-radius: 7; -fx-padding: 6 12 6 12;");

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        HBox header = new HBox(12.0, backBtn, new VBox(2.0, titleLabel, subtitleLabel), headerSpacer, availabilityLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        // Left: cinema-style seat map card
        VBox cabinCard = buildCabinCard();
        HBox.setHgrow(cabinCard, Priority.ALWAYS);

        // Right: booking & fare summary card
        VBox summaryCard = buildSummaryCard();

        HBox body = new HBox(18.0, cabinCard, summaryCard);
        body.setAlignment(Pos.TOP_LEFT);
        VBox.setVgrow(body, Priority.ALWAYS);

        root.getChildren().addAll(header, body);
        getChildren().add(root);

        refreshSeatMap();
    }

    public void applyTheme(Theme theme) {
        if (theme == null) return;
        setStyle("-fx-background-color: " + theme.bg + ";");
        if (!getChildren().isEmpty() && getChildren().get(0) instanceof VBox rootBox) {
            rootBox.setStyle("-fx-background-color: " + theme.bg + ";");
        }
        titleLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: " + theme.textPrimary + ";");
        subtitleLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: " + theme.textMuted + ";");
        availabilityLabel.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: "
                + theme.accentText + "; -fx-background-color: " + theme.accent
                + "; -fx-background-radius: 7; -fx-padding: 6 12 6 12;");
    }

    /**
     * Loads a flight and passenger into the seat selector and refreshes the cinema cabin map.
     */
    public void setBookingContext(Flight flight, Passenger passenger) {
        this.currentFlight = flight;
        this.currentPassenger = passenger;
        this.selectedSeat = null;
        refreshSeatMap();
    }

    /**
     * Rebuilds the cinema seat grid from {@link BookingManager#getSeatMap(String)}.
     */
    public void refreshSeatMap() {
        cabinRowsBox.getChildren().clear();
        seatNodes.clear();

        if (currentFlight == null) {
            subtitleLabel.setText("Choose a flight to preview the cinema-style cabin seat map.");
            flightRouteLabel.setText("-");
            flightMetaLabel.setText("-");
            availabilityLabel.setText("No flight loaded");
            passengerMetaLabel.setText(currentPassenger == null ? "Not signed in" : currentPassenger.getName());
            updateSelectionSummary();
            return;
        }

        subtitleLabel.setText(String.format(
                Locale.ROOT,
                "%s  ·  %s  ·  %s",
                safe(currentFlight.getFlightId()),
                safe(currentFlight.getAirline().getName()),
                safe(currentFlight.getAircraft().getModel())));
        flightRouteLabel.setText(safe(currentFlight.getOrigin()) + "  →  " + safe(currentFlight.getDestination()));
        String charterInfo = "";
        if (currentFlight instanceof airline.flights.CharterFlight cf) {
            int confirmed = bookingManager.getConfirmedPassengerCount(cf.getFlightId());
            charterInfo = String.format(Locale.ROOT, "\nCharter min: %d / %d passengers",
                    confirmed, cf.getMinPassengers());
        }
        flightMetaLabel.setText(String.format(
                Locale.ROOT,
                "Flight %s  ·  %s\nDep: %s\nArr: %s%s",
                safe(currentFlight.getFlightId()),
                safe(currentFlight.getFlightType()),
                currentFlight.getDepartureTime().format(WHEN_FMT),
                currentFlight.getArrivalTime().format(WHEN_FMT),
                charterInfo));
        passengerMetaLabel.setText(currentPassenger == null
                ? "Sign in to reserve a seat"
                : currentPassenger.getName() + " (" + currentPassenger.getRole() + ")");

        UiErrors.run(() -> {
            SeatMap seatMap = bookingManager.getSeatMap(currentFlight.getFlightId());
            if (selectedSeat != null) {
                Seat fresh = seatMap.getSeat(selectedSeat.getSeatNumber());
                selectedSeat = fresh.isAvailable() ? fresh : null;
            }
            availabilityLabel.setText(
                    seatMap.getAvailableCount() + " / " + seatMap.getTotalCount() + " seats available");
            renderCinemaGrid(seatMap);
        });
        updateSelectionSummary();
    }

    /**
     * Returns the currently selected available seat, or {@code null} if none is selected.
     */
    public Seat getSelectedSeat() {
        return selectedSeat;
    }

    /**
     * Registers a callback invoked with the newly created {@code PENDING} {@link Booking} when reserved.
     */
    public void setOnProceedToPayment(Consumer<Booking> handler) {
        this.onProceedToPayment = handler;
    }

    /**
     * Registers a callback for the header {@code ← Back} button and reveals the button when non-null.
     */
    public void setOnBack(Runnable handler) {
        this.onBack = handler;
        boolean visible = handler != null;
        backBtn.setVisible(visible);
        backBtn.setManaged(visible);
    }

    /**
     * Builds a single cinema-armchair node representing a {@link Seat}.
     * Available seats use darker rich colors; unavailable seats use lighter muted colors.
     */
    public static StackPane createCinemaSeatNode(Seat seat, boolean selected) {
        StackPane wrapper = new StackPane();
        wrapper.setMinSize(54.0, 48.0);
        wrapper.setPrefSize(54.0, 48.0);
        wrapper.setMaxSize(54.0, 48.0);

        String backColor;
        String cushionColor;
        String armColor;
        String borderColor;
        String textColor;

        if (selected) {
            backColor = SELECTED_BACK;
            cushionColor = SELECTED_CUSHION;
            armColor = SELECTED_ARM;
            borderColor = SELECTED_BORDER;
            textColor = "#0F2347";
        } else if (!seat.isAvailable()) {
            backColor = UNAVAIL_BACK;
            cushionColor = UNAVAIL_CUSHION;
            armColor = UNAVAIL_ARM;
            borderColor = UNAVAIL_BORDER;
            textColor = "#94A3B8";
        } else if (seat instanceof FirstClassSeat) {
            backColor = FIRST_BACK;
            cushionColor = FIRST_CUSHION;
            armColor = FIRST_ARM;
            borderColor = FIRST_BORDER;
            textColor = "#FDFBF7";
        } else if (seat instanceof BusinessSeat) {
            backColor = BIZ_BACK;
            cushionColor = BIZ_CUSHION;
            armColor = BIZ_ARM;
            borderColor = BIZ_BORDER;
            textColor = "#F8FAFC";
        } else {
            backColor = ECON_BACK;
            cushionColor = ECON_CUSHION;
            armColor = ECON_ARM;
            borderColor = ECON_BORDER;
            textColor = "#F8FAFC";
        }

        // Curved cinema backrest
        StackPane backrest = new StackPane();
        backrest.setMinSize(38.0, 26.0);
        backrest.setPrefSize(38.0, 26.0);
        backrest.setMaxSize(38.0, 26.0);
        backrest.setStyle(String.format(
                Locale.ROOT,
                "-fx-background-color: %s; -fx-border-color: %s; -fx-border-width: %.1f; "
                        + "-fx-background-radius: 10 10 3 3; -fx-border-radius: 10 10 3 3;",
                backColor, borderColor, selected ? 1.8 : 1.3));

        Label seatLbl = new Label(seat.getSeatNumber());
        seatLbl.setStyle(String.format(
                Locale.ROOT,
                "-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: %s;",
                textColor));
        backrest.getChildren().add(seatLbl);

        // Seat base cushion
        Region cushion = new Region();
        cushion.setMinSize(40.0, 12.0);
        cushion.setPrefSize(40.0, 12.0);
        cushion.setMaxSize(40.0, 12.0);
        cushion.setStyle(String.format(
                Locale.ROOT,
                "-fx-background-color: %s; -fx-border-color: %s; -fx-border-width: 1.0; "
                        + "-fx-background-radius: 2 2 6 6; -fx-border-radius: 2 2 6 6;",
                cushionColor, borderColor));

        // Left & right cinema armrests
        Region leftArm = buildArmrest(armColor);
        Region rightArm = buildArmrest(armColor);

        HBox cushionRow = new HBox(1.5, leftArm, cushion, rightArm);
        cushionRow.setAlignment(Pos.BOTTOM_CENTER);

        VBox chair = new VBox(1.5, backrest, cushionRow);
        chair.setAlignment(Pos.CENTER);

        wrapper.getChildren().add(chair);
        if (selected) {
            wrapper.setEffect(new DropShadow(12.0, 0.0, 2.0, SELECTED_GLOW));
        }
        return wrapper;
    }

    private VBox buildCabinCard() {
        // Curved cinema-screen style aircraft nose indicator
        Arc noseArc = new Arc(0.0, 0.0, 220.0, 22.0, 0.0, 180.0);
        noseArc.setType(ArcType.OPEN);
        noseArc.setFill(Color.TRANSPARENT);
        noseArc.setStroke(Color.web("#0F2347"));
        noseArc.setStrokeWidth(4.0);

        Label frontLabel = new Label("✈  FRONT OF CABIN / COCKPIT");
        frontLabel.setStyle("-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: #0F2347; "
                + "-fx-letter-spacing: 1px;");

        VBox screenHeader = new VBox(3.0, noseArc, frontLabel);
        screenHeader.setAlignment(Pos.CENTER);
        screenHeader.setPadding(new Insets(0.0, 0.0, 8.0, 0.0));

        cabinRowsBox.setAlignment(Pos.CENTER);
        cabinRowsBox.setPadding(new Insets(6.0, 10.0, 10.0, 10.0));

        ScrollPane scroll = new ScrollPane(cabinRowsBox);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #F4EFE2; -fx-background-color: transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        HBox legend = new HBox(
                14.0,
                legendChip(FIRST_BACK, FIRST_BORDER, "First (3.5x)"),
                legendChip(BIZ_BACK, BIZ_BORDER, "Business (2.0x)"),
                legendChip(ECON_BACK, ECON_BORDER, "Economy (1.0x)"),
                legendChip(SELECTED_BACK, SELECTED_BORDER, "Selected"),
                legendChip(UNAVAIL_BACK, UNAVAIL_BORDER, "Unavailable"));
        legend.setAlignment(Pos.CENTER);
        legend.setPadding(new Insets(8.0, 4.0, 2.0, 4.0));

        Label legendHint = new Label("Darker cinema seats are available  ·  Lighter seats are unavailable");
        legendHint.setStyle("-fx-font-size: 10.5px; -fx-font-style: italic; -fx-text-fill: #475569;");

        VBox legendBox = new VBox(4.0, legend, legendHint);
        legendBox.setAlignment(Pos.CENTER);

        VBox card = new VBox(10.0, screenHeader, scroll, legendBox);
        card.setStyle(CABIN_CARD_STYLE);
        card.setEffect(new DropShadow(16.0, 0.0, 6.0, CARD_SHADOW));
        return card;
    }

    private VBox buildSummaryCard() {
        Label heading = new Label("Booking Summary");
        heading.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");

        flightRouteLabel.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        flightMetaLabel.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569;");
        flightMetaLabel.setWrapText(true);

        Region rule1 = goldRule();

        Label seatHeading = new Label("SELECTED SEAT");
        seatHeading.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        selectedSeatLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        selectedClassLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #9A7B2C;");

        Label perksHeading = new Label("INCLUDED SERVICES");
        perksHeading.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        servicesBox.setMinHeight(64.0);

        Region rule2 = goldRule();

        Label passHeading = new Label("PASSENGER");
        passHeading.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        passengerMetaLabel.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        Label fareHeading = new Label("ESTIMATED TOTAL");
        fareHeading.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        priceEstimateLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");

        Label cutoffNote = new Label(
                "Changes & cancellations are allowed up to "
                        + bookingManager.getModificationCutoff().toHours()
                        + " hours before departure.");
        cutoffNote.setWrapText(true);
        cutoffNote.setStyle("-fx-font-size: 10.5px; -fx-text-fill: #64748B;");

        reserveBtn.setStyle(PRIMARY_BTN);
        reserveBtn.setMaxWidth(Double.MAX_VALUE);
        reserveBtn.setCursor(Cursor.HAND);
        reserveBtn.setDisable(true);
        reserveBtn.setOnAction(e -> handleReserve());

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox card = new VBox(
                10.0,
                heading,
                flightRouteLabel,
                flightMetaLabel,
                rule1,
                seatHeading,
                selectedSeatLabel,
                selectedClassLabel,
                perksHeading,
                servicesBox,
                rule2,
                passHeading,
                passengerMetaLabel,
                fareHeading,
                priceEstimateLabel,
                cutoffNote,
                spacer,
                reserveBtn);
        card.setMinWidth(295.0);
        card.setPrefWidth(310.0);
        card.setMaxWidth(320.0);
        card.setStyle(SUMMARY_CARD_STYLE);
        card.setEffect(new DropShadow(16.0, 0.0, 6.0, CARD_SHADOW));
        return card;
    }

    private void renderCinemaGrid(SeatMap seatMap) {
        TreeMap<Integer, List<Seat>> rows = new TreeMap<>();
        for (Seat seat : seatMap.getAllSeats()) {
            int rowNum = extractRowNumber(seat.getSeatNumber());
            rows.computeIfAbsent(rowNum, k -> new ArrayList<>()).add(seat);
        }

        int seatsPerRow = seatMap.getSeatsPerRow();
        int aisleAfter = seatsPerRow <= 1 ? -1 : seatsPerRow / 2;
        String lastClass = null;

        for (Map.Entry<Integer, List<Seat>> entry : rows.entrySet()) {
            int rowNum = entry.getKey();
            List<Seat> rowSeats = entry.getValue();
            if (rowSeats.isEmpty()) {
                continue;
            }
            String rowClass = rowSeats.get(0).getSeatClass();
            if (!rowClass.equals(lastClass)) {
                cabinRowsBox.getChildren().add(buildCabinHeader(rowSeats.get(0)));
                lastClass = rowClass;
            }

            HBox rowBox = new HBox(7.0);
            rowBox.setAlignment(Pos.CENTER);

            Label leftNum = rowLabel(rowNum);
            rowBox.getChildren().add(leftNum);

            for (int i = 0; i < rowSeats.size(); i++) {
                if (i == aisleAfter) {
                    Region aisle = new Region();
                    aisle.setMinWidth(28.0);
                    rowBox.getChildren().add(aisle);
                }
                Seat seat = rowSeats.get(i);
                boolean isSelected = selectedSeat != null
                        && selectedSeat.getSeatNumber().equalsIgnoreCase(seat.getSeatNumber());
                StackPane tile = createCinemaSeatNode(seat, isSelected);
                wireSeatInteractions(tile, seat);
                seatNodes.put(seat.getSeatNumber(), tile);
                rowBox.getChildren().add(tile);
            }

            Label rightNum = rowLabel(rowNum);
            rowBox.getChildren().add(rightNum);
            cabinRowsBox.getChildren().add(rowBox);
        }
    }

    private void wireSeatInteractions(StackPane tile, Seat seat) {
        if (!seat.isAvailable()) {
            tile.setCursor(Cursor.DEFAULT);
            return;
        }
        tile.setCursor(Cursor.HAND);
        tile.setOnMouseEntered(e -> {
            if (selectedSeat == null || !selectedSeat.getSeatNumber().equals(seat.getSeatNumber())) {
                animateScale(tile, 1.09, HOVER_MS);
            }
        });
        tile.setOnMouseExited(e -> animateScale(tile, 1.0, HOVER_MS));
        tile.setOnMouseClicked(e -> selectSeat(seat));
    }

    private void selectSeat(Seat seat) {
        if (seat == null || !seat.isAvailable()) {
            return;
        }
        Seat previous = selectedSeat;
        selectedSeat = seat;

        if (previous != null) {
            replaceSeatNode(previous, false);
        }
        StackPane active = replaceSeatNode(seat, true);
        if (active != null) {
            ScaleTransition pop = new ScaleTransition(Duration.millis(SELECT_POP_MS), active);
            pop.setFromX(0.88);
            pop.setFromY(0.88);
            pop.setToX(1.06);
            pop.setToY(1.06);
            pop.setAutoReverse(true);
            pop.setCycleCount(2);
            pop.setInterpolator(Interpolator.EASE_OUT);
            pop.play();
        }
        updateSelectionSummary();
    }

    private StackPane replaceSeatNode(Seat seat, boolean isSelected) {
        StackPane oldNode = seatNodes.get(seat.getSeatNumber());
        if (oldNode == null || !(oldNode.getParent() instanceof HBox row)) {
            return null;
        }
        int idx = row.getChildren().indexOf(oldNode);
        if (idx < 0) {
            return null;
        }
        StackPane replacement = createCinemaSeatNode(seat, isSelected);
        wireSeatInteractions(replacement, seat);
        row.getChildren().set(idx, replacement);
        seatNodes.put(seat.getSeatNumber(), replacement);
        return replacement;
    }

    private void handleReserve() {
        if (currentFlight == null || currentPassenger == null || selectedSeat == null) {
            return;
        }
        UiErrors.run(() -> {
            Booking booking = bookingManager.createBooking(currentPassenger, currentFlight, selectedSeat);
            selectedSeat = null;
            refreshSeatMap();
            if (onProceedToPayment != null) {
                onProceedToPayment.accept(booking);
            }
        });
    }

    private void updateSelectionSummary() {
        servicesBox.getChildren().clear();
        if (selectedSeat == null) {
            selectedSeatLabel.setText("No seat selected");
            selectedClassLabel.setText("-");
            priceEstimateLabel.setText("$0.00");
            Label hint = new Label("Click any darker cinema seat on the left to view perks and fare.");
            hint.setWrapText(true);
            hint.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
            servicesBox.getChildren().add(hint);
            reserveBtn.setDisable(true);
            return;
        }

        selectedSeatLabel.setText("Seat " + selectedSeat.getSeatNumber());
        selectedClassLabel.setText(String.format(
                Locale.ROOT,
                "%s CLASS  ·  %.1fx fare multiplier",
                selectedSeat.getSeatClass(),
                selectedSeat.getPriceMultiplier()));

        for (String service : selectedSeat.getExtraServices()) {
            Label item = new Label("✓  " + service);
            item.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #1E293B;");
            servicesBox.getChildren().add(item);
        }

        if (currentFlight != null && currentPassenger != null) {
            double total = pricingService.calculateFinalPrice(currentFlight, selectedSeat, currentPassenger);
            priceEstimateLabel.setText(String.format(Locale.ROOT, "$%.2f", total));
            reserveBtn.setDisable(false);
        } else if (currentFlight != null) {
            double base = PricingService.round2(
                    currentFlight.calculatePrice() * selectedSeat.getPriceMultiplier() + pricingService.getServiceFee());
            priceEstimateLabel.setText(String.format(Locale.ROOT, "$%.2f", base));
            reserveBtn.setDisable(true);
        } else {
            priceEstimateLabel.setText("$0.00");
            reserveBtn.setDisable(true);
        }
    }

    private HBox buildCabinHeader(Seat sampleSeat) {
        String accent = switch (sampleSeat.getSeatClass()) {
            case FirstClassSeat.SEAT_CLASS -> "#4C1A24";
            case BusinessSeat.SEAT_CLASS -> "#0F3B4C";
            default -> "#152B4A";
        };
        Label badge = new Label(String.format(
                Locale.ROOT,
                "%s CLASS  ·  %.1fx",
                sampleSeat.getSeatClass(),
                sampleSeat.getPriceMultiplier()));
        badge.setStyle(String.format(
                Locale.ROOT,
                "-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: #FDFBF7; "
                        + "-fx-background-color: %s; -fx-background-radius: 6; -fx-padding: 3 10 3 10;",
                accent));
        HBox box = new HBox(badge);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(10.0, 0.0, 2.0, 0.0));
        return box;
    }

    private static Region buildArmrest(String color) {
        Region arm = new Region();
        arm.setMinSize(5.0, 14.0);
        arm.setPrefSize(5.0, 14.0);
        arm.setMaxSize(5.0, 14.0);
        arm.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 2.5;");
        return arm;
    }

    private static Label rowLabel(int rowNum) {
        Label lbl = new Label(String.format(Locale.ROOT, "%02d", rowNum));
        lbl.setMinWidth(24.0);
        lbl.setAlignment(Pos.CENTER);
        lbl.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 10.5px; "
                + "-fx-font-weight: bold; -fx-text-fill: #475569;");
        return lbl;
    }

    private static HBox legendChip(String fillHex, String borderHex, String text) {
        Region swatch = new Region();
        swatch.setMinSize(16.0, 13.0);
        swatch.setPrefSize(16.0, 13.0);
        swatch.setMaxSize(16.0, 13.0);
        swatch.setStyle(String.format(
                Locale.ROOT,
                "-fx-background-color: %s; -fx-border-color: %s; -fx-border-width: 1.3; "
                        + "-fx-background-radius: 5 5 2 2; -fx-border-radius: 5 5 2 2;",
                fillHex, borderHex));
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #334155;");
        HBox item = new HBox(5.0, swatch, label);
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }

    private static Region goldRule() {
        Region line = new Region();
        line.setMinHeight(1.2);
        line.setPrefHeight(1.2);
        line.setMaxHeight(1.2);
        line.setStyle("-fx-background-color: #E2D9C2;");
        return line;
    }

    private static void animateScale(StackPane node, double target, double millis) {
        ScaleTransition st = new ScaleTransition(Duration.millis(millis), node);
        st.setToX(target);
        st.setToY(target);
        st.setInterpolator(Interpolator.EASE_OUT);
        st.play();
    }

    private void loadSharedStylesheet() {
        var cssUrl = getClass().getResource("/airline/ui/resources/style.css");
        if (cssUrl != null) {
            getStylesheets().add(cssUrl.toExternalForm());
        }
    }

    private static int extractRowNumber(String seatNumber) {
        if (seatNumber == null) {
            return 0;
        }
        int i = 0;
        while (i < seatNumber.length() && Character.isDigit(seatNumber.charAt(i))) {
            i++;
        }
        if (i == 0) {
            return 0;
        }
        try {
            return Integer.parseInt(seatNumber.substring(0, i));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String safe(String text) {
        return (text == null || text.isBlank()) ? "-" : text.trim();
    }
}
