package airline.ui;

import airline.booking.Booking;
import airline.booking.Ticket;
import airline.flights.Flight;
import airline.payment.PricingService;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Random;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * Module 3 animated navy-and-gold boarding pass overlay.
 * Supports displaying directly from a {@link Ticket} or from raw formatted ticket fields.
 */
public class TicketView extends StackPane {

    private static final DateTimeFormatter WHEN_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    private static final double PASS_WIDTH = 660.0;
    private static final double MAIN_WIDTH = 465.0;
    private static final double STUB_WIDTH = 195.0;
    private static final double PASS_HEIGHT = 276.0;
    private static final double HEADER_HEIGHT = 54.0;
    private static final double BACKDROP_OPACITY = 0.58;

    private static final double OPEN_MS = 260.0;
    private static final double CLOSE_MS = 200.0;
    private static final double SHIMMER_MS = 580.0;
    private static final double SEAL_POP_MS = 200.0;
    private static final double FLIP_HALF_MS = 160.0;
    private static final double TEAR_MS = 240.0;

    private static final Color SHADOW_COLOR = Color.rgb(0, 0, 0, 0.48);
    private static final Color SEAL_COLOR = Color.web("#166534");
    private static final Color BARCODE_COLOR = Color.web("#0F172A");

    private final Rectangle backdrop = new Rectangle();
    private final StackPane cardContainer = new StackPane();
    private final HBox frontFace = new HBox();
    private final VBox backFace = new VBox(12.0);
    private final StackPane stubWrapper = new StackPane();
    private final Rectangle shimmerBar = new Rectangle(90.0, HEADER_HEIGHT);
    private final Group confirmedSeal = buildConfirmedSeal();

    private final Label frontTicketId = new Label("-");
    private final Label frontClassBadge = new Label("-");
    private final Label frontRoute = new Label("-");
    private final Label frontPassenger = new Label("-");
    private final Label frontFlight = new Label("-");
    private final Label frontDeparture = new Label("-");
    private final Label frontBookingId = new Label("-");
    private final Label frontPrice = new Label("-");

    private final Label stubSeat = new Label("-");
    private final Label stubRoute = new Label("-");
    private final Label stubClass = new Label("-");
    private final Label stubTicketId = new Label("-");
    private final Label tearHintLabel = new Label("Tear Stub");
    private final Pane stubBarcodePane = new Pane();

    private final Label backTicketId = new Label("-");
    private final Label backRoute = new Label("-");
    private final Label backSeat = new Label("-");
    private final Pane backBarcodePane = new Pane();

    private boolean open = false;
    private boolean animating = false;
    private boolean flipped = false;
    private boolean stubTorn = false;
    private Scene attachedScene;
    private final EventHandler<KeyEvent> escFilter;

    /**
     * Creates a hidden animated boarding-pass overlay ready to be mounted on a root {@link StackPane}.
     */
    public TicketView() {
        setMinSize(0.0, 0.0);
        setVisible(false);
        setOpacity(0.0);
        setPickOnBounds(true);

        backdrop.setManaged(false);
        backdrop.widthProperty().bind(widthProperty());
        backdrop.heightProperty().bind(heightProperty());
        backdrop.setFill(Color.BLACK);
        backdrop.setOpacity(0.0);
        backdrop.setOnMouseClicked(e -> close());

        buildFrontFace();
        buildBackFace();
        backFace.setVisible(false);

        cardContainer.setMinSize(PASS_WIDTH, PASS_HEIGHT);
        cardContainer.setPrefSize(PASS_WIDTH, PASS_HEIGHT);
        cardContainer.setMaxSize(PASS_WIDTH, PASS_HEIGHT);
        cardContainer.setEffect(new DropShadow(28.0, 0.0, 12.0, SHADOW_COLOR));
        cardContainer.getChildren().addAll(frontFace, backFace);
        cardContainer.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);

        Label hintFooter = new Label("Click 'Flip Pass' to view barcode  ·  Click 'Tear Stub' to detach  ·  Esc to close");
        hintFooter.setStyle("-fx-font-size: 11px; -fx-text-fill: #CBD5E1;");

        VBox modalStack = new VBox(12.0, cardContainer, hintFooter);
        modalStack.setAlignment(Pos.CENTER);
        modalStack.setPickOnBounds(false);

        getChildren().addAll(backdrop, modalStack);

        escFilter = event -> {
            if (event.getCode() == KeyCode.ESCAPE && open) {
                close();
                event.consume();
            }
        };
    }

    /**
     * Populates and displays the boarding pass from a confirmed {@link Ticket} using default pricing.
     */
    public void show(Ticket ticket) {
        show(ticket, new PricingService());
    }

    /**
     * Populates and displays the boarding pass from a confirmed {@link Ticket} and {@link PricingService}.
     */
    public void show(Ticket ticket, PricingService pricingService) {
        if (ticket == null) {
            return;
        }
        Booking booking = ticket.getBooking();
        Flight flight = booking.getFlight();
        PricingService ps = pricingService == null ? new PricingService() : pricingService;
        double fare = ps.calculateFinalPrice(flight, booking.getSeat(), booking.getPassenger());
        show(
                ticket.getTicketId(),
                booking.getBookingId(),
                booking.getPassenger().getName(),
                flight.getFlightId(),
                flight.getOrigin() + " → " + flight.getDestination(),
                flight.getDepartureTime().format(WHEN_FMT),
                booking.getSeat().getSeatNumber(),
                booking.getSeat().getSeatClass(),
                fare);
    }

    /**
     * Populates the boarding pass from raw formatted fields and plays the open animation.
     */
    public void show(
            String ticketId,
            String bookingId,
            String passengerName,
            String flightId,
            String route,
            String departureText,
            String seatNumber,
            String seatClass,
            double price) {
        if (animating) {
            return;
        }
        resetState();

        String safeTicket = safe(ticketId);
        String safeBooking = safe(bookingId);
        String safePassenger = safe(passengerName);
        String safeFlight = safe(flightId);
        String safeRoute = safe(route);
        String safeDeparture = safe(departureText);
        String safeSeat = safe(seatNumber);
        String safeClass = safe(seatClass);
        String formattedPrice = String.format(Locale.ROOT, "$%.2f", PricingService.round2(price));

        frontTicketId.setText(safeTicket);
        frontClassBadge.setText(safeClass.toUpperCase(Locale.ROOT));
        frontRoute.setText(safeRoute);
        frontPassenger.setText(safePassenger);
        frontFlight.setText(safeFlight);
        frontDeparture.setText(safeDeparture);
        frontBookingId.setText(safeBooking);
        frontPrice.setText(formattedPrice);

        stubSeat.setText(safeSeat);
        stubRoute.setText(safeRoute);
        stubClass.setText(safeClass);
        stubTicketId.setText(safeTicket);
        drawBarcode(stubBarcodePane, safeTicket, 150.0, 36.0);

        backTicketId.setText(safeTicket + "  ·  " + safeBooking);
        backRoute.setText(safeRoute + " (" + safeFlight + ")");
        backSeat.setText("Seat " + safeSeat + "  ·  " + safeClass + "  ·  " + safePassenger);
        drawBarcode(backBarcodePane, safeTicket + safeBooking, 440.0, 62.0);

        open = true;
        animating = true;
        setVisible(true);
        setOpacity(1.0);
        attachEscFilter();

        backdrop.setOpacity(0.0);
        cardContainer.setTranslateY(64.0);
        cardContainer.setScaleX(0.88);
        cardContainer.setScaleY(0.88);
        cardContainer.setOpacity(0.0);

        confirmedSeal.setOpacity(0.0);
        confirmedSeal.setScaleX(1.65);
        confirmedSeal.setScaleY(1.65);

        FadeTransition backdropIn = new FadeTransition(Duration.millis(OPEN_MS), backdrop);
        backdropIn.setFromValue(0.0);
        backdropIn.setToValue(BACKDROP_OPACITY);

        FadeTransition cardFade = new FadeTransition(Duration.millis(OPEN_MS), cardContainer);
        cardFade.setFromValue(0.0);
        cardFade.setToValue(1.0);

        TranslateTransition cardSlide = new TranslateTransition(Duration.millis(OPEN_MS), cardContainer);
        cardSlide.setFromY(64.0);
        cardSlide.setToY(0.0);
        cardSlide.setInterpolator(Interpolator.EASE_OUT);

        ScaleTransition cardScale = new ScaleTransition(Duration.millis(OPEN_MS), cardContainer);
        cardScale.setFromX(0.88);
        cardScale.setFromY(0.88);
        cardScale.setToX(1.0);
        cardScale.setToY(1.0);
        cardScale.setInterpolator(Interpolator.EASE_OUT);

        ParallelTransition entry = new ParallelTransition(backdropIn, cardFade, cardSlide, cardScale);

        shimmerBar.setTranslateX(-120.0);
        shimmerBar.setVisible(true);
        TranslateTransition shimmer = new TranslateTransition(Duration.millis(SHIMMER_MS), shimmerBar);
        shimmer.setFromX(-120.0);
        shimmer.setToX(MAIN_WIDTH + 60.0);
        shimmer.setInterpolator(Interpolator.EASE_BOTH);
        shimmer.setOnFinished(e -> shimmerBar.setVisible(false));

        ScaleTransition sealScale = new ScaleTransition(Duration.millis(SEAL_POP_MS), confirmedSeal);
        sealScale.setFromX(1.65);
        sealScale.setFromY(1.65);
        sealScale.setToX(1.0);
        sealScale.setToY(1.0);
        sealScale.setInterpolator(Interpolator.EASE_OUT);

        FadeTransition sealFade = new FadeTransition(Duration.millis(SEAL_POP_MS), confirmedSeal);
        sealFade.setFromValue(0.0);
        sealFade.setToValue(0.88);

        ParallelTransition flourish = new ParallelTransition(shimmer, new ParallelTransition(sealScale, sealFade));

        SequentialTransition fullOpen = new SequentialTransition(entry, flourish);
        fullOpen.setOnFinished(e -> animating = false);
        fullOpen.play();
    }

    /**
     * Closes the boarding pass overlay with a smooth reverse transition.
     */
    public void close() {
        if (!open || animating) {
            return;
        }
        animating = true;
        detachEscFilter();

        FadeTransition backdropOut = new FadeTransition(Duration.millis(CLOSE_MS), backdrop);
        backdropOut.setFromValue(backdrop.getOpacity());
        backdropOut.setToValue(0.0);

        FadeTransition cardFade = new FadeTransition(Duration.millis(CLOSE_MS), cardContainer);
        cardFade.setFromValue(1.0);
        cardFade.setToValue(0.0);

        TranslateTransition cardDrop = new TranslateTransition(Duration.millis(CLOSE_MS), cardContainer);
        cardDrop.setFromY(0.0);
        cardDrop.setToY(45.0);
        cardDrop.setInterpolator(Interpolator.EASE_IN);

        ParallelTransition exit = new ParallelTransition(backdropOut, cardFade, cardDrop);
        exit.setOnFinished(e -> {
            setVisible(false);
            setOpacity(0.0);
            open = false;
            animating = false;
        });
        exit.play();
    }

    /**
     * Returns {@code true} while the ticket overlay is visible.
     */
    public boolean isOpen() {
        return open;
    }

    private void buildFrontFace() {
        VBox mainPart = new VBox();
        mainPart.setMinSize(MAIN_WIDTH, PASS_HEIGHT);
        mainPart.setPrefSize(MAIN_WIDTH, PASS_HEIGHT);
        mainPart.setMaxSize(MAIN_WIDTH, PASS_HEIGHT);
        mainPart.setStyle(
                "-fx-background-color: #FDF9F0; -fx-background-radius: 14 0 0 14; "
                        + "-fx-border-color: #D4AF37; -fx-border-radius: 14 0 0 14; -fx-border-width: 1.5 0 1.5 1.5;");

        StackPane headerStack = new StackPane();
        headerStack.setMinHeight(HEADER_HEIGHT);
        headerStack.setPrefHeight(HEADER_HEIGHT);
        headerStack.setMaxHeight(HEADER_HEIGHT);
        headerStack.setStyle("-fx-background-color: #0F2347; -fx-background-radius: 12 0 0 0;");

        Rectangle headerClip = new Rectangle(MAIN_WIDTH, HEADER_HEIGHT);
        headerClip.setArcWidth(12.0);
        headerClip.setArcHeight(12.0);
        headerStack.setClip(headerClip);

        shimmerBar.setFill(new LinearGradient(
                0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.rgb(212, 175, 55, 0.0)),
                new Stop(0.5, Color.rgb(250, 204, 21, 0.38)),
                new Stop(1.0, Color.rgb(212, 175, 55, 0.0))));
        shimmerBar.setMouseTransparent(true);
        shimmerBar.setVisible(false);
        StackPane.setAlignment(shimmerBar, Pos.CENTER_LEFT);

        Label brand = new Label("✈ BOARDING PASS");
        brand.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");
        frontClassBadge.setStyle(
                "-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #0F2347; "
                        + "-fx-background-color: #E6C766; -fx-background-radius: 5; -fx-padding: 2 7 2 7;");
        frontTicketId.setStyle(
                "-fx-font-family: 'Consolas', monospace; -fx-font-size: 12.5px; "
                        + "-fx-font-weight: bold; -fx-text-fill: #FFFFFF;");

        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);
        HBox headerRow = new HBox(10.0, brand, frontClassBadge, hSpacer, frontTicketId);
        headerRow.setAlignment(Pos.CENTER_LEFT);
        headerRow.setPadding(new Insets(0.0, 18.0, 0.0, 18.0));

        headerStack.getChildren().addAll(shimmerBar, headerRow);

        frontRoute.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");

        HBox row1 = new HBox(24.0,
                infoField("PASSENGER", frontPassenger),
                infoField("FLIGHT", frontFlight),
                infoField("BOOKING", frontBookingId));
        HBox row2 = new HBox(24.0,
                infoField("DEPARTURE", frontDeparture),
                infoField("FARE PAID", frontPrice));

        Label flipBtn = new Label("↻ Flip Pass");
        flipBtn.setStyle(
                "-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #0F2347; "
                        + "-fx-background-color: #EFE8D6; -fx-background-radius: 6; -fx-padding: 4 10 4 10;");
        flipBtn.setCursor(Cursor.HAND);
        flipBtn.setOnMouseClicked(e -> {
            e.consume();
            flipCard();
        });

        Region bodySpacer = new Region();
        VBox.setVgrow(bodySpacer, Priority.ALWAYS);
        HBox bottomActions = new HBox(flipBtn);
        bottomActions.setAlignment(Pos.CENTER_LEFT);

        VBox bodyContent = new VBox(12.0, frontRoute, row1, row2, bodySpacer, bottomActions);
        bodyContent.setPadding(new Insets(16.0, 18.0, 14.0, 18.0));
        VBox.setVgrow(bodyContent, Priority.ALWAYS);

        StackPane.setAlignment(confirmedSeal, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(confirmedSeal, new Insets(0.0, 18.0, 14.0, 0.0));

        StackPane bodyStack = new StackPane(bodyContent, confirmedSeal);
        VBox.setVgrow(bodyStack, Priority.ALWAYS);
        mainPart.getChildren().addAll(headerStack, bodyStack);

        VBox stubPart = new VBox();
        stubPart.setMinSize(STUB_WIDTH, PASS_HEIGHT);
        stubPart.setPrefSize(STUB_WIDTH, PASS_HEIGHT);
        stubPart.setMaxSize(STUB_WIDTH, PASS_HEIGHT);
        stubPart.setStyle(
                "-fx-background-color: #F7F1E2; -fx-background-radius: 0 14 14 0; "
                        + "-fx-border-color: #D4AF37; -fx-border-radius: 0 14 14 0; -fx-border-width: 1.5 1.5 1.5 0;");

        HBox stubHeader = new HBox();
        stubHeader.setMinHeight(HEADER_HEIGHT);
        stubHeader.setPrefHeight(HEADER_HEIGHT);
        stubHeader.setMaxHeight(HEADER_HEIGHT);
        stubHeader.setAlignment(Pos.CENTER_LEFT);
        stubHeader.setPadding(new Insets(0.0, 14.0, 0.0, 14.0));
        stubHeader.setStyle("-fx-background-color: #0F2347; -fx-background-radius: 0 12 0 0;");

        Label seatCaption = new Label("SEAT");
        seatCaption.setStyle("-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-text-fill: #CBD5E1;");
        stubSeat.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");

        Label closeBtn = new Label("✕");
        closeBtn.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #CBD5E1;");
        closeBtn.setCursor(Cursor.HAND);
        closeBtn.setOnMouseClicked(e -> {
            e.consume();
            close();
        });

        Region sSpacer = new Region();
        HBox.setHgrow(sSpacer, Priority.ALWAYS);
        stubHeader.getChildren().addAll(new VBox(0.0, seatCaption, stubSeat), sSpacer, closeBtn);

        stubRoute.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        stubClass.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        stubTicketId.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 10px; -fx-text-fill: #475569;");

        stubBarcodePane.setMinSize(150.0, 36.0);
        stubBarcodePane.setPrefSize(150.0, 36.0);
        stubBarcodePane.setMaxSize(150.0, 36.0);

        tearHintLabel.setStyle(
                "-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: #0F2347; "
                        + "-fx-background-color: #E6C766; -fx-background-radius: 6; -fx-padding: 3 9 3 9;");
        tearHintLabel.setCursor(Cursor.HAND);
        tearHintLabel.setOnMouseClicked(e -> {
            e.consume();
            toggleTearStub();
        });

        Region stubSpacer = new Region();
        VBox.setVgrow(stubSpacer, Priority.ALWAYS);

        VBox stubBody = new VBox(8.0, stubRoute, stubClass, stubBarcodePane, stubTicketId, stubSpacer, tearHintLabel);
        stubBody.setPadding(new Insets(14.0, 14.0, 14.0, 18.0));
        VBox.setVgrow(stubBody, Priority.ALWAYS);

        stubPart.getChildren().addAll(stubHeader, stubBody);

        Line perfLine = new Line(0.0, 12.0, 0.0, PASS_HEIGHT - 12.0);
        perfLine.setStroke(Color.web("#94A3B8"));
        perfLine.setStrokeWidth(1.4);
        perfLine.getStrokeDashArray().setAll(5.0, 5.0);
        perfLine.setMouseTransparent(true);
        StackPane.setAlignment(perfLine, Pos.CENTER_LEFT);

        stubWrapper.getChildren().addAll(stubPart, perfLine);
        frontFace.getChildren().addAll(mainPart, stubWrapper);
    }

    private void buildBackFace() {
        backFace.setMinSize(PASS_WIDTH, PASS_HEIGHT);
        backFace.setPrefSize(PASS_WIDTH, PASS_HEIGHT);
        backFace.setMaxSize(PASS_WIDTH, PASS_HEIGHT);
        backFace.setPadding(new Insets(20.0, 26.0, 18.0, 26.0));
        backFace.setAlignment(Pos.CENTER);
        backFace.setStyle(
                "-fx-background-color: #FDF9F0; -fx-background-radius: 14; "
                        + "-fx-border-color: #D4AF37; -fx-border-radius: 14; -fx-border-width: 1.5;");

        Label title = new Label("ELECTRONIC BOARDING BARCODE");
        title.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #9A7B2C;");

        backRoute.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        backSeat.setStyle("-fx-font-size: 12px; -fx-text-fill: #334155;");
        backTicketId.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 12px; -fx-text-fill: #475569;");

        backBarcodePane.setMinSize(440.0, 62.0);
        backBarcodePane.setPrefSize(440.0, 62.0);
        backBarcodePane.setMaxSize(440.0, 62.0);

        Label notice = new Label("Present this boarding pass and valid passport at the gate 30 minutes before departure.");
        notice.setStyle("-fx-font-size: 10.5px; -fx-font-style: italic; -fx-text-fill: #64748B;");

        Label flipBackBtn = new Label("↻ Back to Front");
        flipBackBtn.setStyle(
                "-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #F8FAFC; "
                        + "-fx-background-color: #0F2347; -fx-background-radius: 6; -fx-padding: 5 12 5 12;");
        flipBackBtn.setCursor(Cursor.HAND);
        flipBackBtn.setOnMouseClicked(e -> {
            e.consume();
            flipCard();
        });

        backFace.getChildren().addAll(title, backRoute, backSeat, backBarcodePane, backTicketId, notice, flipBackBtn);
    }

    private void flipCard() {
        if (animating) {
            return;
        }
        animating = true;

        ScaleTransition shrink = new ScaleTransition(Duration.millis(FLIP_HALF_MS), cardContainer);
        shrink.setFromX(1.0);
        shrink.setToX(0.0);
        shrink.setInterpolator(Interpolator.EASE_IN);
        shrink.setOnFinished(e -> {
            flipped = !flipped;
            frontFace.setVisible(!flipped);
            backFace.setVisible(flipped);
        });

        ScaleTransition expand = new ScaleTransition(Duration.millis(FLIP_HALF_MS), cardContainer);
        expand.setFromX(0.0);
        expand.setToX(1.0);
        expand.setInterpolator(Interpolator.EASE_OUT);

        SequentialTransition flip = new SequentialTransition(shrink, expand);
        flip.setOnFinished(e -> animating = false);
        flip.play();
    }

    private void toggleTearStub() {
        if (animating) {
            return;
        }
        animating = true;
        stubTorn = !stubTorn;

        TranslateTransition move = new TranslateTransition(Duration.millis(TEAR_MS), stubWrapper);
        move.setToX(stubTorn ? 22.0 : 0.0);
        move.setToY(stubTorn ? 12.0 : 0.0);
        move.setInterpolator(Interpolator.EASE_OUT);

        RotateTransition tilt = new RotateTransition(Duration.millis(TEAR_MS), stubWrapper);
        tilt.setToAngle(stubTorn ? 6.5 : 0.0);
        tilt.setInterpolator(Interpolator.EASE_OUT);

        ParallelTransition tear = new ParallelTransition(move, tilt);
        tear.setOnFinished(e -> {
            tearHintLabel.setText(stubTorn ? "Reattach" : "Tear Stub");
            animating = false;
        });
        tear.play();
    }

    private void resetState() {
        flipped = false;
        stubTorn = false;
        frontFace.setVisible(true);
        backFace.setVisible(false);
        cardContainer.setScaleX(1.0);
        cardContainer.setScaleY(1.0);
        stubWrapper.setTranslateX(0.0);
        stubWrapper.setTranslateY(0.0);
        stubWrapper.setRotate(0.0);
        tearHintLabel.setText("Tear Stub");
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

    private static Group buildConfirmedSeal() {
        Circle outer = new Circle(28.0, Color.TRANSPARENT);
        outer.setStroke(SEAL_COLOR);
        outer.setStrokeWidth(2.0);

        Circle inner = new Circle(23.0, Color.TRANSPARENT);
        inner.setStroke(SEAL_COLOR);
        inner.setStrokeWidth(0.9);
        inner.setOpacity(0.75);

        Label text = new Label("CONFIRMED");
        text.setStyle("-fx-font-size: 7.5px; -fx-font-weight: bold; -fx-text-fill: #166534;");
        StackPane badge = new StackPane(outer, inner, text);
        badge.setMinSize(60.0, 60.0);
        badge.setPrefSize(60.0, 60.0);

        Group g = new Group(badge);
        g.setRotate(-12.0);
        g.setMouseTransparent(true);
        return g;
    }

    private static void drawBarcode(Pane target, String seedText, double width, double height) {
        target.getChildren().clear();
        Random rng = new Random(seedText.hashCode());
        double x = 0.0;
        while (x < width - 3.0) {
            double barW = 1.5 + rng.nextInt(3) * 1.2;
            if (x + barW > width) {
                break;
            }
            if (rng.nextDouble() > 0.35) {
                Rectangle bar = new Rectangle(x, 0.0, barW, height);
                bar.setFill(BARCODE_COLOR);
                target.getChildren().add(bar);
            }
            x += barW + 1.4 + rng.nextInt(2) * 1.1;
        }
    }

    private static VBox infoField(String caption, Label valueLabel) {
        Label k = new Label(caption);
        k.setStyle("-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        valueLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        return new VBox(2.0, k, valueLabel);
    }

    private static String safe(String text) {
        return (text == null || text.isBlank()) ? "-" : text.trim();
    }
}
