package airline.ui;

import airline.booking.Booking;
import airline.booking.Seat;
import airline.exceptions.InvalidInputException;
import airline.exceptions.PaymentFailedException;
import airline.flights.Flight;
import airline.payment.CashPayment;
import airline.payment.CreditCardPayment;
import airline.payment.Invoice;
import airline.payment.Payment;
import airline.payment.PaymentManager;
import airline.payment.PricingService;
import airline.payment.WalletPayment;
import airline.users.Passenger;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Random;
import java.util.function.Consumer;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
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
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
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

public class PaymentPanel extends StackPane {

    public static final String METHOD_CARD = "CARD";
    public static final String METHOD_WALLET = "WALLET";
    public static final String METHOD_CASH = "CASH";

    private static final double PANEL_MAX_WIDTH = 860.0;
    private static final double CARD_W = 296.0;
    private static final double CARD_H = 172.0;
    private static final double BACKDROP_OPACITY = 0.58;

    private static final Color PANEL_SHADOW = Color.rgb(15, 23, 42, 0.30);
    private static final Color MODAL_SHADOW = Color.rgb(0, 0, 0, 0.48);
    private static final Color PAID_GREEN = Color.web("#166534");
    private static final Color BARCODE_DARK = Color.web("#0F172A");

    // matches the navy ivory and gold palette from LoginPanel, MyBookingsPanel, and TicketView
    private static final String ROOT_STYLE =
            "-fx-background-color: linear-gradient(to bottom right, #0B1626, #162B4D);";
    private static final String MAIN_CARD_STYLE =
            "-fx-background-color: #FDFBF7; -fx-background-radius: 14; "
                    + "-fx-border-color: #D4AF37; -fx-border-radius: 14; -fx-border-width: 1.5;";
    private static final String SUB_CARD_STYLE =
            "-fx-background-color: #F7F1E2; -fx-background-radius: 11; "
                    + "-fx-border-color: #E2D9C2; -fx-border-radius: 11; -fx-border-width: 1.1; "
                    + "-fx-padding: 14;";
    private static final String INPUT_STYLE =
            "-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; -fx-border-radius: 7; "
                    + "-fx-background-radius: 7; -fx-padding: 8 10 8 10; -fx-font-size: 13px;";
    private static final String FIELD_LABEL_STYLE =
            "-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #334155;";
    private static final String TAB_ACTIVE_STYLE =
            "-fx-background-color: #0F2347; -fx-text-fill: #D4AF37; -fx-font-weight: bold; "
                    + "-fx-font-size: 12px; -fx-background-radius: 7; -fx-padding: 7 12 7 12;";
    private static final String TAB_INACTIVE_STYLE =
            "-fx-background-color: transparent; -fx-text-fill: #475569; -fx-font-weight: bold; "
                    + "-fx-font-size: 12px; -fx-background-radius: 7; -fx-padding: 7 12 7 12;";
    private static final String PAY_BTN_STYLE =
            "-fx-background-color: #0F2347; -fx-text-fill: #D4AF37; -fx-font-weight: bold; "
                    + "-fx-font-size: 13.5px; -fx-background-radius: 9; -fx-padding: 11 18 11 18;";
    private static final String SECONDARY_BTN_STYLE =
            "-fx-background-color: #EFE8D6; -fx-text-fill: #0F2347; -fx-font-weight: bold; "
                    + "-fx-font-size: 11.5px; -fx-background-radius: 7; -fx-padding: 6 12 6 12;";
    private static final String BANNER_ERROR_STYLE =
            "-fx-background-color: #FEE2E2; -fx-text-fill: #991B1B; -fx-background-radius: 8; "
                    + "-fx-border-color: #FCA5A5; -fx-border-radius: 8; -fx-padding: 8 11 8 11; "
                    + "-fx-font-size: 11.5px; -fx-font-weight: bold;";
    private static final String BANNER_SUCCESS_STYLE =
            "-fx-background-color: #DCFCE7; -fx-text-fill: #166534; -fx-background-radius: 8; "
                    + "-fx-border-color: #86EFAC; -fx-border-radius: 8; -fx-padding: 8 11 8 11; "
                    + "-fx-font-size: 11.5px; -fx-font-weight: bold;";
    private static final String BANNER_GOLD_STYLE =
            "-fx-background-color: #FEF3C7; -fx-text-fill: #92400E; -fx-background-radius: 8; "
                    + "-fx-border-color: #D4AF37; -fx-border-radius: 8; -fx-padding: 8 11 8 11; "
                    + "-fx-font-size: 11.5px; -fx-font-weight: bold;";

    private static final String NAVY_CARD_FACE_STYLE =
            "-fx-background-color: linear-gradient(to bottom right, #0B1626, #173463); "
                    + "-fx-background-radius: 14; -fx-border-color: #D4AF37; "
                    + "-fx-border-radius: 14; -fx-border-width: 1.5; -fx-padding: 16;";
    private static final String BLACK_GOLD_CARD_STYLE =
            "-fx-background-color: linear-gradient(to bottom right, #0A0A0D, #29220F, #0F0F14); "
                    + "-fx-background-radius: 14; -fx-border-color: #FACC15; "
                    + "-fx-border-radius: 14; -fx-border-width: 2.0; -fx-padding: 16;";

    private final PaymentManager paymentManager;
    private Booking currentBooking;
    private Invoice lastInvoice;
    private String selectedMethod = METHOD_CARD;

    private Consumer<Invoice> onPaymentSuccess;
    private Runnable onBack;
    private Runnable onWalletChanged;

    // header and main shell controls
    private final VBox mainCard = new VBox();
    private final Rectangle headerShimmer = new Rectangle(110.0, 58.0);
    private final Label planeEmblem = new Label("✈");
    private final Label headerBookingBadge = new Label("NO BOOKING");
    private final Button backBtn = new Button("← Back");
    private final Label statusBanner = new Label();

    // fare breakdown labels
    private final Label routeLabel = new Label("-");
    private final Label flightMetaLabel = new Label("Select a booking to continue checkout.");
    private final Label passengerTierBadge = new Label("-");
    private final Label baseFareValue = new Label("$0.00");
    private final Label seatMultiplierValue = new Label("x1.00 ($0.00)");
    private final Label discountRowLabel = new Label("Tier Discount (0%):");
    private final Label discountValue = new Label("-$0.00");
    private final Label feeValue = new Label("$25.00");
    private final Label totalValue = new Label("$0.00");

    // interactive credit card preview nodes
    private final StackPane creditCardVisual = new StackPane();
    private final VBox cardFrontFace = new VBox(12.0);
    private final VBox cardBackFace = new VBox(10.0);
    private final Rectangle cardSheenBar = new Rectangle(75.0, CARD_H);
    private final Label cardNetworkLabel = new Label("SKY CARD");
    private final Label cardEditionBadge = new Label("AIRLINE PAY");
    private final Label cardNumberPreview = new Label("••••  ••••  ••••  ••••");
    private final Label cardHolderPreview = new Label("PASSENGER");
    private final Label cardExpiryPreview = new Label("MM/YY");
    private final Label cardBackHint = new Label("SIMULATED LUHN + EXPIRY VERIFICATION");
    private boolean cardFlipped = false;
    private boolean cardFlipping = false;
    private boolean goldenSkinActive = false;

    // wallet and cash preview nodes
    private final VBox walletPreviewCard = new VBox(10.0);
    private final Label walletCurrentLabel = new Label("$0.00");
    private final Label walletAfterLabel = new Label("$0.00");
    private final Label walletStatusLabel = new Label("-");
    private final ProgressBar walletCoverageBar = new ProgressBar(0.0);

    private final VBox cashPreviewCard = new VBox(8.0);
    private final Label cashRefLabel = new Label("Counter Reference: -");
    private final Label cashAmountLabel = new Label("$0.00");

    // right column tabs and inputs
    private final Button cardTabBtn = new Button("Credit Card");
    private final Button walletTabBtn = new Button("Wallet");
    private final Button cashTabBtn = new Button("Cash");
    private final StackPane previewHost = new StackPane();
    private final StackPane formHost = new StackPane();
    private final VBox cardForm = new VBox(10.0);
    private final VBox walletForm = new VBox(10.0);
    private final VBox cashForm = new VBox(10.0);
    private final TextField cardNumberField = new TextField();
    private final TextField cardExpiryField = new TextField();
    private final Label walletFormSummary = new Label();
    private final Button payButton = new Button("Complete Payment");

    // runway progress bar played right when a payment succeeds
    private final Pane runwayPane = new Pane();
    private final Label runwayPlane = new Label("✈");
    private final Line runwayTrack = new Line();

    // overlay layers for easter eggs, confetti, and animated invoice receipt
    private final Pane effectsLayer = new Pane();
    private final StackPane invoiceModalHost = new StackPane();
    private final Rectangle modalBackdrop = new Rectangle();
    private final VBox invoiceModalCard = new VBox(12.0);
    private final Group paidStamp = buildPaidStamp();
    private final Rectangle invoiceShimmer = new Rectangle(95.0, 52.0);
    private final Label invoiceSubtitle = new Label("-");
    private final TextArea invoiceReceiptArea = new TextArea();
    private final Pane invoiceBarcodePane = new Pane();

    // easter egg counters
    private int planeClickCount = 0;
    private int chipClickCount = 0;
    private int cardFlipCount = 0;
    private boolean invoiceModalOpen = false;
    private boolean busyAnimating = false;
    private Scene attachedScene;
    private final EventHandler<KeyEvent> keyFilter;

    public PaymentPanel(PaymentManager paymentManager) {
        this(paymentManager, null);
    }

    public PaymentPanel(PaymentManager paymentManager, Booking booking) {
        if (paymentManager == null) {
            throw new InvalidInputException("PaymentManager cannot be null.");
        }
        this.paymentManager = paymentManager;

        setStyle(ROOT_STYLE);
        setPadding(Insets.EMPTY);
        setMinSize(0.0, 0.0);

        buildMainCard();
        buildInvoiceOverlay();

        effectsLayer.setMouseTransparent(true);
        effectsLayer.setPickOnBounds(false);
        effectsLayer.setMinSize(0.0, 0.0);
        effectsLayer.setPrefSize(0.0, 0.0);

        // wrapper centers the card and holds its drop shadow so ScrollPane never clips or pushes the card off screen
        StackPane scrollContent = new StackPane(mainCard);
        scrollContent.setAlignment(Pos.TOP_CENTER);
        scrollContent.setPadding(new Insets(14.0, 18.0, 18.0, 18.0));

        ScrollPane scroll = new ScrollPane(scrollContent);
        scroll.setMinSize(0.0, 0.0);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(false);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

        getChildren().addAll(scroll, effectsLayer, invoiceModalHost);

        // esc closes invoice overlay, ctrl+shift+t fills a valid demo card as a handy presentation shortcut
        keyFilter = event -> {
            if (event.getCode() == KeyCode.ESCAPE && invoiceModalOpen) {
                closeInvoiceOverlay();
                event.consume();
            } else if (event.isControlDown() && event.isShiftDown() && event.getCode() == KeyCode.T) {
                triggerDemoCardShortcut();
                event.consume();
            }
        };

        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (oldScene != null && attachedScene == oldScene) {
                oldScene.removeEventFilter(KeyEvent.KEY_PRESSED, keyFilter);
                attachedScene = null;
            }
            if (newScene != null) {
                newScene.addEventFilter(KeyEvent.KEY_PRESSED, keyFilter);
                attachedScene = newScene;
            }
        });

        selectMethod(METHOD_CARD);
        setBooking(booking);
        playEntryAnimation();
    }

    // builds the right concrete Payment subclass for the chosen method, kept static so junit can test it without javafx
    public static Payment buildPaymentMethod(
            Passenger payer,
            String methodType,
            String cardNumber,
            String expiry) {
        if (payer == null) {
            throw new InvalidInputException("Payer cannot be null.");
        }
        if (methodType == null || methodType.isBlank()) {
            throw new InvalidInputException("Payment method is required.");
        }
        String normalized = methodType.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case METHOD_CARD -> new CreditCardPayment(payer, cardNumber, expiry);
            case METHOD_WALLET -> new WalletPayment(payer);
            case METHOD_CASH -> new CashPayment(payer);
            default -> throw new InvalidInputException("Unsupported payment method: " + methodType);
        };
    }

    // runs PaymentManager.pay and generateInvoice in one testable helper called inside UiErrors.run
    public static Invoice executePayment(
            PaymentManager manager,
            Booking booking,
            String methodType,
            String cardNumber,
            String expiry) throws PaymentFailedException {
        if (manager == null) {
            throw new InvalidInputException("PaymentManager cannot be null.");
        }
        if (booking == null) {
            throw new InvalidInputException("No booking selected for payment.");
        }
        Payment method = buildPaymentMethod(booking.getPassenger(), methodType, cardNumber, expiry);
        Payment completed = manager.pay(booking, method);
        return manager.generateInvoice(booking, completed);
    }

    // detects card network prefix for the live visual card badge
    public static String detectCardNetwork(String rawCardNumber) {
        if (rawCardNumber == null) {
            return "SKY CARD";
        }
        String digits = rawCardNumber.replaceAll("\\D", "");
        if (digits.startsWith("4")) {
            return "VISA";
        }
        if (digits.startsWith("5") || digits.startsWith("2")) {
            return "MASTERCARD";
        }
        if (digits.startsWith("34") || digits.startsWith("37")) {
            return "AMEX";
        }
        return "SKY CARD";
    }

    // formats partial or full card digits into 4-digit groups for the card front display
    public static String formatCardPreview(String rawCardNumber) {
        String digits = rawCardNumber == null ? "" : rawCardNumber.replaceAll("\\D", "");
        if (digits.length() > 16) {
            digits = digits.substring(0, 16);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            if (i > 0 && i % 4 == 0) {
                sb.append("  ");
            }
            sb.append(i < digits.length() ? digits.charAt(i) : '•');
        }
        return sb.toString();
    }

    // easter egg check: known demo Luhn test cards unlock the black and gold captain card skin
    public static boolean isGoldenTestCard(String rawCardNumber) {
        if (rawCardNumber == null) {
            return false;
        }
        String digits = rawCardNumber.replaceAll("\\D", "");
        return "4242424242424242".equals(digits) || "5555555555554444".equals(digits);
    }

    public Booking getBooking() {
        return currentBooking;
    }

    public Invoice getLastInvoice() {
        return lastInvoice;
    }

    public String getSelectedMethod() {
        return selectedMethod;
    }

    public void setOnPaymentSuccess(Consumer<Invoice> onPaymentSuccess) {
        this.onPaymentSuccess = onPaymentSuccess;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
        boolean hasBack = onBack != null;
        backBtn.setVisible(hasBack);
        backBtn.setManaged(hasBack);
    }

    public void setOnWalletChanged(Runnable onWalletChanged) {
        this.onWalletChanged = onWalletChanged;
    }

    public void setBooking(Booking booking) {
        this.currentBooking = booking;
        hideBanner();
        refreshBookingDetails();
        playHeaderShimmer();
    }

    public void selectMethod(String methodType) {
        String normalized = methodType == null ? METHOD_CARD : methodType.trim().toUpperCase(Locale.ROOT);
        if (!METHOD_CARD.equals(normalized) && !METHOD_WALLET.equals(normalized) && !METHOD_CASH.equals(normalized)) {
            normalized = METHOD_CARD;
        }
        this.selectedMethod = normalized;
        hideBanner();

        cardTabBtn.setStyle(METHOD_CARD.equals(normalized) ? TAB_ACTIVE_STYLE : TAB_INACTIVE_STYLE);
        walletTabBtn.setStyle(METHOD_WALLET.equals(normalized) ? TAB_ACTIVE_STYLE : TAB_INACTIVE_STYLE);
        cashTabBtn.setStyle(METHOD_CASH.equals(normalized) ? TAB_ACTIVE_STYLE : TAB_INACTIVE_STYLE);

        Node activePreview = METHOD_CARD.equals(normalized)
                ? creditCardVisual
                : METHOD_WALLET.equals(normalized) ? walletPreviewCard : cashPreviewCard;
        Node activeForm = METHOD_CARD.equals(normalized)
                ? cardForm
                : METHOD_WALLET.equals(normalized) ? walletForm : cashForm;

        swapNodeWithFade(creditCardVisual, activePreview == creditCardVisual);
        swapNodeWithFade(walletPreviewCard, activePreview == walletPreviewCard);
        swapNodeWithFade(cashPreviewCard, activePreview == cashPreviewCard);

        swapNodeWithFade(cardForm, activeForm == cardForm);
        swapNodeWithFade(walletForm, activeForm == walletForm);
        swapNodeWithFade(cashForm, activeForm == cashForm);

        refreshWalletView();
        updatePayButtonText();
    }

    private void buildMainCard() {
        mainCard.setMinWidth(0.0);
        mainCard.setPrefWidth(Region.USE_COMPUTED_SIZE);
        mainCard.setMaxWidth(PANEL_MAX_WIDTH);
        mainCard.setMaxHeight(USE_PREF_SIZE);
        mainCard.setStyle(MAIN_CARD_STYLE);
        mainCard.setEffect(new DropShadow(18.0, 0.0, 6.0, PANEL_SHADOW));

        StackPane header = buildHeaderBar();

        statusBanner.setMaxWidth(Double.MAX_VALUE);
        statusBanner.setWrapText(true);
        hideBanner();

        VBox leftColumn = buildLeftSummaryColumn();
        VBox rightColumn = buildRightCheckoutColumn();
        HBox.setHgrow(leftColumn, Priority.ALWAYS);
        HBox.setHgrow(rightColumn, Priority.ALWAYS);

        HBox columns = new HBox(18.0, leftColumn, rightColumn);
        columns.setAlignment(Pos.TOP_CENTER);

        VBox body = new VBox(12.0, statusBanner, columns);
        body.setPadding(new Insets(16.0, 18.0, 18.0, 18.0));

        mainCard.getChildren().addAll(header, body);
    }

    private StackPane buildHeaderBar() {
        StackPane headerStack = new StackPane();
        headerStack.setMinHeight(56.0);
        headerStack.setPrefHeight(56.0);
        headerStack.setMaxHeight(56.0);
        headerStack.setStyle("-fx-background-color: #0F2347; -fx-background-radius: 12 12 0 0;");

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(headerStack.widthProperty());
        clip.heightProperty().bind(headerStack.heightProperty());
        clip.setArcWidth(14.0);
        clip.setArcHeight(14.0);
        headerStack.setClip(clip);

        headerShimmer.setFill(new LinearGradient(
                0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.rgb(212, 175, 55, 0.0)),
                new Stop(0.5, Color.rgb(250, 204, 21, 0.36)),
                new Stop(1.0, Color.rgb(212, 175, 55, 0.0))));
        // keep shimmer unmanaged so translating it across never pushes layout bounds
        headerShimmer.setManaged(false);
        headerShimmer.setLayoutY(0.0);
        headerShimmer.heightProperty().bind(headerStack.heightProperty());
        headerShimmer.setMouseTransparent(true);
        headerShimmer.setVisible(false);

        // easter egg: clicking the plane emblem 3 times triggers a golden flyby across the panel
        planeEmblem.setStyle("-fx-font-size: 18px; -fx-text-fill: #D4AF37;");
        planeEmblem.setCursor(Cursor.HAND);
        planeEmblem.setOnMouseClicked(e -> handlePlaneEasterEggClick());

        Label title = new Label("EXPRESS CHECKOUT");
        title.setStyle("-fx-font-size: 13.5px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");

        Label subtitle = new Label("Secure Payment & Instant Invoice");
        subtitle.setStyle("-fx-font-size: 10.5px; -fx-text-fill: #CBD5E1;");

        VBox titleBox = new VBox(1.0, title, subtitle);
        titleBox.setAlignment(Pos.CENTER_LEFT);
        titleBox.setMaxHeight(USE_PREF_SIZE);

        headerBookingBadge.setStyle(
                "-fx-font-family: 'Consolas', monospace; -fx-font-size: 11px; -fx-font-weight: bold; "
                        + "-fx-text-fill: #0F2347; -fx-background-color: #E6C766; "
                        + "-fx-background-radius: 6; -fx-padding: 3 9 3 9;");

        backBtn.setStyle(SECONDARY_BTN_STYLE);
        backBtn.setCursor(Cursor.HAND);
        backBtn.setVisible(false);
        backBtn.setManaged(false);
        backBtn.setOnAction(e -> {
            if (onBack != null) {
                onBack.run();
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(10.0, planeEmblem, titleBox, spacer, headerBookingBadge, backBtn);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(0.0, 18.0, 0.0, 18.0));

        headerStack.getChildren().addAll(headerShimmer, row);
        return headerStack;
    }

    private VBox buildLeftSummaryColumn() {
        VBox col = new VBox(12.0);
        col.setMinWidth(0.0);
        col.setPrefWidth(340.0);

        buildCreditCardPreview();
        buildWalletPreview();
        buildCashPreview();

        previewHost.setMinHeight(CARD_H + 8.0);
        previewHost.setAlignment(Pos.CENTER);
        previewHost.getChildren().addAll(creditCardVisual, walletPreviewCard, cashPreviewCard);

        VBox summaryCard = buildFareBreakdownCard();
        col.getChildren().addAll(previewHost, summaryCard);
        return col;
    }

    private VBox buildFareBreakdownCard() {
        VBox card = new VBox(8.0);
        card.setStyle(SUB_CARD_STYLE);

        Label section = new Label("FARE BREAKDOWN");
        section.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #9A7B2C;");

        routeLabel.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        flightMetaLabel.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569;");
        flightMetaLabel.setWrapText(true);

        passengerTierBadge.setStyle(
                "-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: #0F2347; "
                        + "-fx-background-color: #E6C766; -fx-background-radius: 6; -fx-padding: 3 8 3 8;");
        passengerTierBadge.setCursor(Cursor.HAND);
        // clicking the tier badge spawns tiny gold stars for vip and frequent flyer members
        passengerTierBadge.setOnMouseClicked(e -> {
            if (currentBooking != null
                    && paymentManager.getPricingService().getDiscountRate(currentBooking.getPassenger()) > 0.0) {
                spawnGoldSparkles(10);
                showGoldBanner("✦ Loyalty perk active! Your tier discount is applied automatically.");
            }
        });

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);
        HBox routeHeader = new HBox(8.0, routeLabel, topSpacer, passengerTierBadge);
        routeHeader.setAlignment(Pos.CENTER_LEFT);

        Region dash1 = dashedDivider();
        Region dash2 = dashedDivider();

        discountValue.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #166534;");
        totalValue.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 20px; "
                + "-fx-font-weight: bold; -fx-text-fill: #0F2347;");

        Label totalCaption = new Label("TOTAL DUE");
        totalCaption.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        Region totalSpacer = new Region();
        HBox.setHgrow(totalSpacer, Priority.ALWAYS);
        HBox totalRow = new HBox(8.0, totalCaption, totalSpacer, totalValue);
        totalRow.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(
                section,
                routeHeader,
                flightMetaLabel,
                dash1,
                priceRow("Flight Fare:", baseFareValue),
                priceRow("Seat Class:", seatMultiplierValue),
                priceRow(discountRowLabel, discountValue),
                priceRow("Service Fee:", feeValue),
                dash2,
                totalRow);
        return card;
    }

    private void buildCreditCardPreview() {
        creditCardVisual.setMinSize(CARD_W, CARD_H);
        creditCardVisual.setPrefSize(CARD_W, CARD_H);
        creditCardVisual.setMaxSize(CARD_W, CARD_H);
        creditCardVisual.setCursor(Cursor.HAND);
        creditCardVisual.setEffect(new DropShadow(20.0, 0.0, 8.0, Color.rgb(15, 23, 42, 0.35)));

        // front face of the interactive card
        cardFrontFace.setMinSize(CARD_W, CARD_H);
        cardFrontFace.setPrefSize(CARD_W, CARD_H);
        cardFrontFace.setMaxSize(CARD_W, CARD_H);
        cardFrontFace.setStyle(NAVY_CARD_FACE_STYLE);

        cardEditionBadge.setStyle(
                "-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");
        cardNetworkLabel.setStyle(
                "-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #F8FAFC;");
        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);
        HBox cardTopRow = new HBox(8.0, cardEditionBadge, topSpacer, cardNetworkLabel);
        cardTopRow.setAlignment(Pos.CENTER_LEFT);

        // emv gold chip with a hidden 5-click lounge easter egg
        Rectangle chip = new Rectangle(40.0, 28.0);
        chip.setArcWidth(6.0);
        chip.setArcHeight(6.0);
        chip.setFill(new LinearGradient(
                0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.web("#FDE68A")),
                new Stop(0.5, Color.web("#D4AF37")),
                new Stop(1.0, Color.web("#9A7B2C"))));
        chip.setStroke(Color.web("#FEF3C7"));
        chip.setStrokeWidth(0.8);
        chip.setCursor(Cursor.HAND);
        chip.setOnMouseClicked(e -> {
            e.consume();
            handleChipEasterEggClick();
        });

        Label contactless = new Label(")))  click card to flip");
        contactless.setStyle("-fx-font-size: 10px; -fx-text-fill: #94A3B8;");
        HBox chipRow = new HBox(12.0, chip, contactless);
        chipRow.setAlignment(Pos.CENTER_LEFT);

        cardNumberPreview.setStyle(
                "-fx-font-family: 'Consolas', monospace; -fx-font-size: 15px; "
                        + "-fx-font-weight: bold; -fx-text-fill: #F8FAFC;");

        Label holderCap = new Label("CARDHOLDER");
        holderCap.setStyle("-fx-font-size: 8.5px; -fx-text-fill: #94A3B8;");
        cardHolderPreview.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #F8FAFC;");

        Label expCap = new Label("EXPIRES");
        expCap.setStyle("-fx-font-size: 8.5px; -fx-text-fill: #94A3B8;");
        cardExpiryPreview.setStyle(
                "-fx-font-family: 'Consolas', monospace; -fx-font-size: 12.5px; "
                        + "-fx-font-weight: bold; -fx-text-fill: #E6C766;");

        Region botSpacer = new Region();
        HBox.setHgrow(botSpacer, Priority.ALWAYS);
        HBox cardBottomRow = new HBox(10.0,
                new VBox(2.0, holderCap, cardHolderPreview),
                botSpacer,
                new VBox(2.0, expCap, cardExpiryPreview));
        cardBottomRow.setAlignment(Pos.BOTTOM_LEFT);

        Region midSpacer = new Region();
        VBox.setVgrow(midSpacer, Priority.ALWAYS);
        cardFrontFace.getChildren().addAll(cardTopRow, chipRow, midSpacer, cardNumberPreview, cardBottomRow);

        // back face of the card revealed when user clicks it
        cardBackFace.setMinSize(CARD_W, CARD_H);
        cardBackFace.setPrefSize(CARD_W, CARD_H);
        cardBackFace.setMaxSize(CARD_W, CARD_H);
        cardBackFace.setStyle(NAVY_CARD_FACE_STYLE);
        cardBackFace.setVisible(false);

        Rectangle magStripe = new Rectangle(CARD_W - 34.0, 34.0, Color.web("#020617"));
        magStripe.setArcWidth(4.0);
        magStripe.setArcHeight(4.0);

        HBox sigStrip = new HBox();
        sigStrip.setAlignment(Pos.CENTER_RIGHT);
        sigStrip.setPadding(new Insets(6.0, 10.0, 6.0, 10.0));
        sigStrip.setStyle("-fx-background-color: #FDF9F0; -fx-background-radius: 5;");
        Label sigText = new Label("AUTHORIZED · SECURE");
        sigText.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 11px; "
                + "-fx-font-style: italic; -fx-text-fill: #0F2347;");
        sigStrip.getChildren().add(sigText);

        cardBackHint.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #E6C766;");
        Label flipBackTip = new Label("Click card again to return to front");
        flipBackTip.setStyle("-fx-font-size: 10px; -fx-text-fill: #CBD5E1;");

        Region backSpacer = new Region();
        VBox.setVgrow(backSpacer, Priority.ALWAYS);
        cardBackFace.getChildren().addAll(magStripe, sigStrip, backSpacer, cardBackHint, flipBackTip);

        // moving sheen highlight clipped inside card bounds
        cardSheenBar.setFill(new LinearGradient(
                0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.rgb(255, 255, 255, 0.0)),
                new Stop(0.5, Color.rgb(250, 204, 21, 0.35)),
                new Stop(1.0, Color.rgb(255, 255, 255, 0.0))));
        cardSheenBar.setManaged(false);
        cardSheenBar.setLayoutY(0.0);
        cardSheenBar.setMouseTransparent(true);
        cardSheenBar.setVisible(false);

        Rectangle cardClip = new Rectangle(CARD_W, CARD_H);
        cardClip.setArcWidth(26.0);
        cardClip.setArcHeight(26.0);

        StackPane cardInner = new StackPane(cardFrontFace, cardBackFace, cardSheenBar);
        cardInner.setClip(cardClip);
        creditCardVisual.getChildren().add(cardInner);

        creditCardVisual.setOnMouseClicked(e -> flipCreditCardVisual());
        addHoverLift(creditCardVisual, 1.02);
    }

    private void buildWalletPreview() {
        walletPreviewCard.setMinSize(CARD_W, CARD_H);
        walletPreviewCard.setPrefSize(CARD_W, CARD_H);
        walletPreviewCard.setMaxSize(CARD_W, CARD_H);
        walletPreviewCard.setStyle(NAVY_CARD_FACE_STYLE);
        walletPreviewCard.setEffect(new DropShadow(20.0, 0.0, 8.0, Color.rgb(15, 23, 42, 0.35)));

        Label header = new Label("PASSENGER WALLET VAULT");
        header.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");

        walletCurrentLabel.setStyle(
                "-fx-font-family: 'Consolas', monospace; -fx-font-size: 26px; "
                        + "-fx-font-weight: bold; -fx-text-fill: #F8FAFC;");

        walletCoverageBar.setMaxWidth(Double.MAX_VALUE);
        walletCoverageBar.setPrefHeight(10.0);
        walletCoverageBar.setStyle("-fx-accent: #D4AF37;");

        walletAfterLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #E6C766;");
        walletStatusLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #CBD5E1;");
        walletStatusLabel.setWrapText(true);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        walletPreviewCard.getChildren().addAll(
                header, walletCurrentLabel, walletCoverageBar, spacer, walletAfterLabel, walletStatusLabel);
    }

    private void buildCashPreview() {
        cashPreviewCard.setMinSize(CARD_W, CARD_H);
        cashPreviewCard.setPrefSize(CARD_W, CARD_H);
        cashPreviewCard.setMaxSize(CARD_W, CARD_H);
        cashPreviewCard.setStyle(
                "-fx-background-color: #FDF9F0; -fx-background-radius: 14; "
                        + "-fx-border-color: #D4AF37; -fx-border-radius: 14; -fx-border-width: 1.6; "
                        + "-fx-padding: 16;");
        cashPreviewCard.setEffect(new DropShadow(18.0, 0.0, 7.0, Color.rgb(15, 23, 42, 0.28)));

        Label title = new Label("AIRPORT CASHIER VOUCHER");
        title.setStyle("-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: #9A7B2C;");

        cashRefLabel.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 12.5px; "
                + "-fx-font-weight: bold; -fx-text-fill: #0F2347;");
        cashAmountLabel.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 24px; "
                + "-fx-font-weight: bold; -fx-text-fill: #0F2347;");

        Region perf = dashedDivider();
        Label note = new Label("Settles instantly at the airport ticket desk with zero card fees.");
        note.setStyle("-fx-font-size: 11px; -fx-text-fill: #475569;");
        note.setWrapText(true);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        cashPreviewCard.getChildren().addAll(title, cashRefLabel, cashAmountLabel, spacer, perf, note);
    }

    private VBox buildRightCheckoutColumn() {
        VBox col = new VBox(12.0);
        col.setMinWidth(0.0);
        col.setPrefWidth(340.0);

        Label chooseLabel = new Label("SELECT PAYMENT METHOD");
        chooseLabel.setStyle("-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: #9A7B2C;");

        HBox methodTabs = buildMethodTabBar();

        buildCardForm();
        buildWalletForm();
        buildCashForm();

        formHost.getChildren().addAll(cardForm, walletForm, cashForm);
        formHost.setAlignment(Pos.TOP_LEFT);

        buildRunwayProgress();

        payButton.setStyle(PAY_BTN_STYLE);
        payButton.setMaxWidth(Double.MAX_VALUE);
        payButton.setCursor(Cursor.HAND);
        payButton.setOnAction(e -> handlePayAction());
        addHoverLift(payButton, 1.015);

        Label shortcutHint = new Label("Tip: Click the card to flip  ·  Ctrl+Shift+T fills a demo card");
        shortcutHint.setStyle("-fx-font-size: 10.5px; -fx-text-fill: #64748B;");

        col.getChildren().addAll(chooseLabel, methodTabs, formHost, runwayPane, payButton, shortcutHint);
        return col;
    }

    private HBox buildMethodTabBar() {
        for (Button btn : new Button[] { cardTabBtn, walletTabBtn, cashTabBtn }) {
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setCursor(Cursor.HAND);
            HBox.setHgrow(btn, Priority.ALWAYS);
        }
        cardTabBtn.setOnAction(e -> selectMethod(METHOD_CARD));
        walletTabBtn.setOnAction(e -> selectMethod(METHOD_WALLET));
        cashTabBtn.setOnAction(e -> selectMethod(METHOD_CASH));

        HBox bar = new HBox(6.0, cardTabBtn, walletTabBtn, cashTabBtn);
        bar.setStyle("-fx-background-color: #EFE8D6; -fx-background-radius: 9; -fx-padding: 4;");
        return bar;
    }

    private void buildCardForm() {
        cardNumberField.setPromptText("e.g. 4242-4242-4242-4242");
        cardNumberField.setStyle(INPUT_STYLE);
        cardNumberField.textProperty().addListener((obs, oldVal, newVal) -> updateLiveCardPreview());

        cardExpiryField.setPromptText("MM/YY");
        cardExpiryField.setStyle(INPUT_STYLE);
        cardExpiryField.textProperty().addListener((obs, oldVal, newVal) -> {
            String trimmed = newVal == null ? "" : newVal.trim();
            cardExpiryPreview.setText(trimmed.isEmpty() ? "MM/YY" : trimmed);
        });
        cardExpiryField.setOnAction(e -> handlePayAction());

        Label simulatedNote = new Label(
                "Simulated card check: validates Luhn card format and non-expired MM/YY date.");
        simulatedNote.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        simulatedNote.setWrapText(true);

        cardForm.getChildren().addAll(
                labeledField("Card Number", cardNumberField),
                labeledField("Expiry Date (MM/YY)", cardExpiryField),
                simulatedNote);
    }

    private void buildWalletForm() {
        walletFormSummary.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #334155;");
        walletFormSummary.setWrapText(true);

        Label walletRule = new Label(
                "WalletPayment withdraws directly from your Passenger wallet balance and refunds right back to it if cancelled.");
        walletRule.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        walletRule.setWrapText(true);

        walletForm.setStyle(SUB_CARD_STYLE);
        walletForm.getChildren().addAll(walletFormSummary, walletRule);
    }

    private void buildCashForm() {
        Label heading = new Label("Pay with Cash");
        heading.setStyle("-fx-font-size: 13.5px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");

        Label body = new Label(
                "No card details or wallet balance required. Confirming below records a CASH payment and issues your official invoice immediately.");
        body.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        body.setWrapText(true);

        cashForm.setStyle(SUB_CARD_STYLE);
        cashForm.getChildren().addAll(heading, body);
    }

    private void buildRunwayProgress() {
        runwayPane.setMinHeight(24.0);
        runwayPane.setPrefHeight(24.0);
        runwayPane.setVisible(false);
        runwayPane.setManaged(false);

        runwayTrack.setStartX(8.0);
        runwayTrack.setStartY(12.0);
        runwayTrack.endXProperty().bind(runwayPane.widthProperty().subtract(8.0));
        runwayTrack.setEndY(12.0);
        runwayTrack.setStroke(Color.web("#D4AF37"));
        runwayTrack.setStrokeWidth(1.5);
        runwayTrack.getStrokeDashArray().setAll(5.0, 5.0);

        runwayPlane.setStyle("-fx-font-size: 15px; -fx-text-fill: #0F2347;");
        runwayPlane.setLayoutY(1.0);
        runwayPane.getChildren().addAll(runwayTrack, runwayPlane);
    }

    private void buildInvoiceOverlay() {
        // unmanaged so binding to parent width/height never locks PaymentPanel from shrinking on resize
        modalBackdrop.setManaged(false);
        modalBackdrop.widthProperty().bind(widthProperty());
        modalBackdrop.heightProperty().bind(heightProperty());
        modalBackdrop.setFill(Color.BLACK);
        modalBackdrop.setOpacity(0.0);
        modalBackdrop.setOnMouseClicked(e -> closeInvoiceOverlay());

        invoiceModalHost.setMinSize(0.0, 0.0);

        invoiceModalCard.setMinWidth(360.0);
        invoiceModalCard.setPrefWidth(480.0);
        invoiceModalCard.setMaxWidth(480.0);
        invoiceModalCard.setMaxHeight(USE_PREF_SIZE);
        invoiceModalCard.setStyle(
                "-fx-background-color: #FDF9F0; -fx-background-radius: 14; "
                        + "-fx-border-color: #D4AF37; -fx-border-radius: 14; -fx-border-width: 1.8;");
        invoiceModalCard.setEffect(new DropShadow(24.0, 0.0, 10.0, MODAL_SHADOW));
        invoiceModalCard.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);

        StackPane modalHeader = new StackPane();
        modalHeader.setMinHeight(48.0);
        modalHeader.setPrefHeight(48.0);
        modalHeader.setStyle("-fx-background-color: #0F2347; -fx-background-radius: 12 12 0 0;");

        Rectangle mClip = new Rectangle();
        mClip.widthProperty().bind(modalHeader.widthProperty());
        mClip.heightProperty().bind(modalHeader.heightProperty());
        mClip.setArcWidth(14.0);
        mClip.setArcHeight(14.0);
        modalHeader.setClip(mClip);

        invoiceShimmer.setFill(new LinearGradient(
                0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.rgb(212, 175, 55, 0.0)),
                new Stop(0.5, Color.rgb(250, 204, 21, 0.42)),
                new Stop(1.0, Color.rgb(212, 175, 55, 0.0))));
        invoiceShimmer.setManaged(false);
        invoiceShimmer.setLayoutY(0.0);
        invoiceShimmer.heightProperty().bind(modalHeader.heightProperty());
        invoiceShimmer.setMouseTransparent(true);
        invoiceShimmer.setVisible(false);

        Label modalTitle = new Label("✈ PAYMENT CONFIRMED · INVOICE");
        modalTitle.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");
        Label closeX = new Label("✕");
        closeX.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #CBD5E1;");
        closeX.setCursor(Cursor.HAND);
        closeX.setOnMouseClicked(e -> closeInvoiceOverlay());

        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);
        HBox hRow = new HBox(10.0, modalTitle, hSpacer, closeX);
        hRow.setAlignment(Pos.CENTER_LEFT);
        hRow.setPadding(new Insets(0.0, 18.0, 0.0, 18.0));
        modalHeader.getChildren().addAll(invoiceShimmer, hRow);

        invoiceSubtitle.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #334155;");

        invoiceReceiptArea.setEditable(false);
        invoiceReceiptArea.setPrefRowCount(10);
        invoiceReceiptArea.setWrapText(false);
        invoiceReceiptArea.setStyle(
                "-fx-font-family: 'Consolas', monospace; -fx-font-size: 11px; "
                        + "-fx-control-inner-background: #FFFFFF; -fx-text-fill: #0F172A; "
                        + "-fx-border-color: #E2D9C2; -fx-border-radius: 8;");

        StackPane receiptStack = new StackPane(invoiceReceiptArea, paidStamp);
        StackPane.setAlignment(paidStamp, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(paidStamp, new Insets(0.0, 16.0, 12.0, 0.0));

        invoiceBarcodePane.setMinSize(340.0, 32.0);
        invoiceBarcodePane.setPrefSize(340.0, 32.0);
        invoiceBarcodePane.setMaxSize(340.0, 32.0);

        Button doneBtn = new Button("Done");
        doneBtn.setStyle(PAY_BTN_STYLE);
        doneBtn.setCursor(Cursor.HAND);
        doneBtn.setOnAction(e -> closeInvoiceOverlay());

        VBox modalBody = new VBox(8.0, invoiceSubtitle, receiptStack, invoiceBarcodePane, doneBtn);
        modalBody.setAlignment(Pos.CENTER);
        modalBody.setPadding(new Insets(12.0, 16.0, 14.0, 16.0));

        invoiceModalCard.getChildren().addAll(modalHeader, modalBody);

        // scrollable host lets the invoice modal still fit cleanly even inside short windows
        StackPane modalCenter = new StackPane(invoiceModalCard);
        modalCenter.setAlignment(Pos.CENTER);
        modalCenter.setPadding(new Insets(12.0));
        modalCenter.setPickOnBounds(false);

        ScrollPane modalScroll = new ScrollPane(modalCenter);
        modalScroll.setFitToWidth(true);
        modalScroll.setFitToHeight(true);
        modalScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        modalScroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        modalScroll.setOnMouseClicked(e -> {
            if (e.getTarget() == modalScroll || e.getTarget() == modalCenter) {
                closeInvoiceOverlay();
            }
        });

        invoiceModalHost.getChildren().addAll(modalBackdrop, modalScroll);
        invoiceModalHost.setVisible(false);
        invoiceModalHost.setPickOnBounds(true);
    }

    private void handlePayAction() {
        if (busyAnimating) {
            return;
        }
        hideBanner();

        if (currentBooking == null) {
            showError("No booking is currently loaded for payment.");
            playShake(mainCard);
            return;
        }

        final Invoice[] created = new Invoice[1];
        // goes through UiErrors.run so both AirlineException and InvalidInputException show in one place per contract v2.1
        boolean succeeded = UiErrors.run(() -> {
            created[0] = executePayment(
                    paymentManager,
                    currentBooking,
                    selectedMethod,
                    cardNumberField.getText(),
                    cardExpiryField.getText());
        });

        if (!succeeded || created[0] == null) {
            showError("Payment was declined. Please check your payment details and try again.");
            playShake(METHOD_CARD.equals(selectedMethod) ? creditCardVisual : formHost);
            refreshWalletView();
            return;
        }

        lastInvoice = created[0];
        if (METHOD_WALLET.equals(selectedMethod) && onWalletChanged != null) {
            onWalletChanged.run();
        }
        refreshWalletView();
        playSuccessTakeoffAndInvoice(lastInvoice);
    }

    private void refreshBookingDetails() {
        if (currentBooking == null) {
            headerBookingBadge.setText("NO BOOKING");
            routeLabel.setText("No Booking Loaded");
            flightMetaLabel.setText("Pick a flight and seat first to calculate your fare.");
            passengerTierBadge.setText("-");
            baseFareValue.setText("$0.00");
            seatMultiplierValue.setText("x1.00 ($0.00)");
            discountRowLabel.setText("Tier Discount (0%):");
            discountValue.setText("-$0.00");
            feeValue.setText(formatMoney(paymentManager.getPricingService().getServiceFee()));
            totalValue.setText("$0.00");
            cardHolderPreview.setText("PASSENGER");
            cashRefLabel.setText("Counter Reference: -");
            cashAmountLabel.setText("$0.00");
            payButton.setDisable(true);
            refreshWalletView();
            updatePayButtonText();
            return;
        }

        payButton.setDisable(false);
        Flight flight = currentBooking.getFlight();
        Seat seat = currentBooking.getSeat();
        Passenger passenger = currentBooking.getPassenger();
        PricingService pricing = paymentManager.getPricingService();

        double basePrice = PricingService.round2(flight.calculatePrice());
        double seatAdjusted = pricing.calculateSeatAdjustedFare(flight, seat);
        double discountRate = pricing.getDiscountRate(passenger);
        double discountAmt = pricing.calculateDiscountAmount(flight, seat, passenger);
        double fee = pricing.getServiceFee();
        double finalTotal = pricing.calculateFinalPrice(flight, seat, passenger);

        headerBookingBadge.setText(currentBooking.getBookingId());
        routeLabel.setText(flight.getOrigin() + " → " + flight.getDestination());
        flightMetaLabel.setText(String.format(
                Locale.ROOT,
                "%s (%s)  ·  Seat %s (%s)  ·  %s",
                flight.getFlightId(),
                flight.getFlightType(),
                seat.getSeatNumber(),
                seat.getSeatClass(),
                passenger.getName()));

        if (discountRate > 0.0) {
            passengerTierBadge.setText(String.format(Locale.ROOT, "✦ %s %.0f%% OFF",
                    passenger.getRole(), discountRate * 100.0));
        } else {
            passengerTierBadge.setText(passenger.getRole());
        }

        baseFareValue.setText(formatMoney(basePrice));
        seatMultiplierValue.setText(String.format(Locale.ROOT, "x%.2f (%s)",
                seat.getPriceMultiplier(), formatMoney(seatAdjusted)));
        discountRowLabel.setText(String.format(Locale.ROOT, "Tier Discount (%.0f%%):", discountRate * 100.0));
        discountValue.setText("-" + formatMoney(discountAmt));
        feeValue.setText(formatMoney(fee));

        animateTotalRoll(finalTotal);

        cardHolderPreview.setText(passenger.getName().toUpperCase(Locale.ROOT));
        cashRefLabel.setText("Counter Reference: " + currentBooking.getBookingId());
        cashAmountLabel.setText(formatMoney(finalTotal));

        refreshWalletView();
        updatePayButtonText();
    }

    private void refreshWalletView() {
        if (currentBooking == null) {
            walletCurrentLabel.setText("$0.00");
            walletAfterLabel.setText("Remaining after payment: $0.00");
            walletStatusLabel.setText("Load a booking to inspect wallet coverage.");
            walletCoverageBar.setProgress(0.0);
            walletFormSummary.setText("No booking loaded.");
            return;
        }
        Passenger passenger = currentBooking.getPassenger();
        PricingService pricing = paymentManager.getPricingService();
        double total = pricing.calculateFinalPrice(
                currentBooking.getFlight(), currentBooking.getSeat(), passenger);
        double balance = PricingService.round2(passenger.getWalletBalance());
        double ratio = total <= 0.0 ? 1.0 : Math.min(1.0, balance / total);

        walletCurrentLabel.setText(formatMoney(balance));
        walletCoverageBar.setProgress(ratio);

        if (balance >= total) {
            double remaining = PricingService.round2(balance - total);
            walletAfterLabel.setText("Remaining after payment: " + formatMoney(remaining));
            walletStatusLabel.setText("Sufficient balance for instant settlement.");
            walletCoverageBar.setStyle("-fx-accent: #22C55E;");
            walletFormSummary.setText(String.format(
                    Locale.ROOT,
                    "Available Wallet Balance: %s  ·  Total Due: %s  ·  Ready to pay.",
                    formatMoney(balance), formatMoney(total)));
        } else {
            double shortfall = PricingService.round2(total - balance);
            walletAfterLabel.setText("Shortfall: " + formatMoney(shortfall));
            walletStatusLabel.setText("Wallet balance is below total due. Top up or choose Card/Cash.");
            walletCoverageBar.setStyle("-fx-accent: #EF4444;");
            walletFormSummary.setText(String.format(
                    Locale.ROOT,
                    "Available Wallet Balance: %s  ·  Short by %s (attempting payment will raise InsufficientFundsException).",
                    formatMoney(balance), formatMoney(shortfall)));
        }
    }

    private void updateLiveCardPreview() {
        String raw = cardNumberField.getText();
        cardNumberPreview.setText(formatCardPreview(raw));
        cardNetworkLabel.setText(detectCardNetwork(raw));

        boolean golden = isGoldenTestCard(raw);
        if (golden && !goldenSkinActive) {
            goldenSkinActive = true;
            cardFrontFace.setStyle(BLACK_GOLD_CARD_STYLE);
            cardBackFace.setStyle(BLACK_GOLD_CARD_STYLE);
            cardEditionBadge.setText("★ CAPTAIN'S BLACK CARD");
            playCardSheen();
            spawnGoldSparkles(12);
            showGoldBanner("★ Captain's Black Card unlocked! (Valid Luhn demo card detected)");
        } else if (!golden && goldenSkinActive) {
            goldenSkinActive = false;
            cardFrontFace.setStyle(NAVY_CARD_FACE_STYLE);
            cardBackFace.setStyle(NAVY_CARD_FACE_STYLE);
            cardEditionBadge.setText("AIRLINE PAY");
        }
    }

    private void updatePayButtonText() {
        if (currentBooking == null) {
            payButton.setText("Complete Payment");
            return;
        }
        double total = paymentManager.getPricingService().calculateFinalPrice(
                currentBooking.getFlight(), currentBooking.getSeat(), currentBooking.getPassenger());
        String verb = switch (selectedMethod) {
            case METHOD_WALLET -> "Pay with Wallet";
            case METHOD_CASH -> "Confirm Cash Payment";
            default -> "Pay with Card";
        };
        payButton.setText(verb + "  ·  " + formatMoney(total));
    }

    // ---------- animations and easter eggs ----------

    private void playEntryAnimation() {
        mainCard.setOpacity(0.0);
        mainCard.setTranslateY(24.0);

        FadeTransition fade = new FadeTransition(Duration.millis(280.0), mainCard);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);

        TranslateTransition slide = new TranslateTransition(Duration.millis(280.0), mainCard);
        slide.setFromY(24.0);
        slide.setToY(0.0);
        slide.setInterpolator(Interpolator.EASE_OUT);

        ParallelTransition intro = new ParallelTransition(fade, slide);
        intro.setOnFinished(e -> playHeaderShimmer());
        intro.play();
    }

    private void playHeaderShimmer() {
        double width = mainCard.getWidth() > 0 ? mainCard.getWidth() : PANEL_MAX_WIDTH;
        headerShimmer.setTranslateX(-140.0);
        headerShimmer.setVisible(true);
        TranslateTransition sweep = new TranslateTransition(Duration.millis(620.0), headerShimmer);
        sweep.setFromX(-140.0);
        sweep.setToX(width + 100.0);
        sweep.setInterpolator(Interpolator.EASE_BOTH);
        sweep.setOnFinished(e -> headerShimmer.setVisible(false));
        sweep.play();
    }

    private void playCardSheen() {
        cardSheenBar.setTranslateX(-100.0);
        cardSheenBar.setVisible(true);
        TranslateTransition sweep = new TranslateTransition(Duration.millis(520.0), cardSheenBar);
        sweep.setFromX(-100.0);
        sweep.setToX(CARD_W + 80.0);
        sweep.setInterpolator(Interpolator.EASE_BOTH);
        sweep.setOnFinished(e -> cardSheenBar.setVisible(false));
        sweep.play();
    }

    private void animateTotalRoll(double targetTotal) {
        DoubleProperty animated = new SimpleDoubleProperty(0.0);
        animated.addListener((obs, o, n) -> totalValue.setText(formatMoney(n.doubleValue())));
        Timeline roll = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(animated, 0.0)),
                new KeyFrame(Duration.millis(360.0), new KeyValue(animated, targetTotal, Interpolator.EASE_OUT)));
        roll.play();
    }

    private void flipCreditCardVisual() {
        if (cardFlipping) {
            return;
        }
        cardFlipping = true;

        ScaleTransition shrink = new ScaleTransition(Duration.millis(150.0), creditCardVisual);
        shrink.setFromX(1.0);
        shrink.setToX(0.0);
        shrink.setInterpolator(Interpolator.EASE_IN);
        shrink.setOnFinished(e -> {
            cardFlipped = !cardFlipped;
            cardFrontFace.setVisible(!cardFlipped);
            cardBackFace.setVisible(cardFlipped);
        });

        ScaleTransition expand = new ScaleTransition(Duration.millis(150.0), creditCardVisual);
        expand.setFromX(0.0);
        expand.setToX(1.0);
        expand.setInterpolator(Interpolator.EASE_OUT);

        SequentialTransition flip = new SequentialTransition(shrink, expand);
        flip.setOnFinished(e -> {
            cardFlipping = false;
            playCardSheen();
            cardFlipCount++;
            if (cardFlipCount == 3) {
                cardBackHint.setText("★ SECRET FLIP MASTER · READY FOR TAKEOFF ★");
                showGoldBanner("↻ Nice card tricks! You found the 3-flip easter egg.");
                spawnGoldSparkles(10);
            }
        });
        flip.play();
    }

    private void playShake(Node target) {
        TranslateTransition t1 = new TranslateTransition(Duration.millis(48.0), target);
        t1.setByX(-9.0);
        TranslateTransition t2 = new TranslateTransition(Duration.millis(48.0), target);
        t2.setByX(18.0);
        TranslateTransition t3 = new TranslateTransition(Duration.millis(48.0), target);
        t3.setByX(-16.0);
        TranslateTransition t4 = new TranslateTransition(Duration.millis(48.0), target);
        t4.setByX(12.0);
        TranslateTransition t5 = new TranslateTransition(Duration.millis(48.0), target);
        t5.setByX(-5.0);
        SequentialTransition shake = new SequentialTransition(t1, t2, t3, t4, t5);
        shake.setOnFinished(e -> target.setTranslateX(0.0));
        shake.play();
    }

    private void playSuccessTakeoffAndInvoice(Invoice invoice) {
        busyAnimating = true;
        payButton.setDisable(true);
        runwayPane.setVisible(true);
        runwayPane.setManaged(true);
        runwayPlane.setTranslateX(0.0);

        double travel = Math.max(240.0, runwayPane.getWidth() - 28.0);
        TranslateTransition flight = new TranslateTransition(Duration.millis(460.0), runwayPlane);
        flight.setFromX(0.0);
        flight.setToX(travel);
        flight.setInterpolator(Interpolator.EASE_IN);
        flight.setOnFinished(e -> {
            runwayPane.setVisible(false);
            runwayPane.setManaged(false);
            busyAnimating = false;
            payButton.setDisable(false);
            showSuccess("Payment " + invoice.getPayment().getPaymentId()
                    + " completed (" + formatMoney(invoice.getTotalAmount()) + ").");
            spawnGoldSparkles(22);
            openInvoiceOverlay(invoice);
            if (onPaymentSuccess != null) {
                onPaymentSuccess.accept(invoice);
            }
        });
        flight.play();
    }

    private void openInvoiceOverlay(Invoice invoice) {
        invoiceSubtitle.setText(String.format(
                Locale.ROOT,
                "Booking %s  ·  Payment %s (%s)  ·  %s",
                invoice.getBooking().getBookingId(),
                invoice.getPayment().getPaymentId(),
                invoice.getPayment().getPaymentType(),
                formatMoney(invoice.getTotalAmount())));
        invoiceReceiptArea.setText(invoice.formatReceipt());
        drawBarcode(invoiceBarcodePane,
                invoice.getPayment().getPaymentId() + invoice.getBooking().getBookingId(),
                340.0, 32.0);

        invoiceModalOpen = true;
        invoiceModalHost.setVisible(true);

        modalBackdrop.setOpacity(0.0);
        invoiceModalCard.setOpacity(0.0);
        invoiceModalCard.setTranslateY(46.0);
        invoiceModalCard.setScaleX(0.90);
        invoiceModalCard.setScaleY(0.90);

        paidStamp.setOpacity(0.0);
        paidStamp.setScaleX(1.9);
        paidStamp.setScaleY(1.9);

        FadeTransition bgIn = new FadeTransition(Duration.millis(220.0), modalBackdrop);
        bgIn.setToValue(BACKDROP_OPACITY);

        FadeTransition cardIn = new FadeTransition(Duration.millis(220.0), invoiceModalCard);
        cardIn.setToValue(1.0);

        TranslateTransition cardUp = new TranslateTransition(Duration.millis(220.0), invoiceModalCard);
        cardUp.setToY(0.0);
        cardUp.setInterpolator(Interpolator.EASE_OUT);

        ScaleTransition cardPop = new ScaleTransition(Duration.millis(220.0), invoiceModalCard);
        cardPop.setToX(1.0);
        cardPop.setToY(1.0);
        cardPop.setInterpolator(Interpolator.EASE_OUT);

        // shimmer across invoice header + slamming green PAID ink stamp
        invoiceShimmer.setTranslateX(-120.0);
        invoiceShimmer.setVisible(true);
        TranslateTransition shimmer = new TranslateTransition(Duration.millis(520.0), invoiceShimmer);
        shimmer.setFromX(-120.0);
        shimmer.setToX(540.0);
        shimmer.setOnFinished(e -> invoiceShimmer.setVisible(false));

        ScaleTransition stampSlam = new ScaleTransition(Duration.millis(210.0), paidStamp);
        stampSlam.setFromX(1.9);
        stampSlam.setFromY(1.9);
        stampSlam.setToX(1.0);
        stampSlam.setToY(1.0);
        stampSlam.setInterpolator(Interpolator.EASE_OUT);

        FadeTransition stampFade = new FadeTransition(Duration.millis(170.0), paidStamp);
        stampFade.setFromValue(0.0);
        stampFade.setToValue(0.90);

        SequentialTransition seq = new SequentialTransition(
                new ParallelTransition(bgIn, cardIn, cardUp, cardPop),
                new ParallelTransition(shimmer, stampSlam, stampFade));
        seq.play();
    }

    private void closeInvoiceOverlay() {
        if (!invoiceModalOpen) {
            return;
        }
        FadeTransition bgOut = new FadeTransition(Duration.millis(170.0), modalBackdrop);
        bgOut.setToValue(0.0);
        FadeTransition cardOut = new FadeTransition(Duration.millis(170.0), invoiceModalCard);
        cardOut.setToValue(0.0);
        TranslateTransition cardDown = new TranslateTransition(Duration.millis(170.0), invoiceModalCard);
        cardDown.setToY(32.0);

        ParallelTransition close = new ParallelTransition(bgOut, cardOut, cardDown);
        close.setOnFinished(e -> {
            invoiceModalHost.setVisible(false);
            invoiceModalOpen = false;
        });
        close.play();
    }

    // easter egg 2: clicking the header plane 3 times launches a golden flyby across the whole screen
    private void handlePlaneEasterEggClick() {
        RotateTransition spin = new RotateTransition(Duration.millis(260.0), planeEmblem);
        spin.setByAngle(360.0);
        spin.play();

        planeClickCount++;
        if (planeClickCount >= 3) {
            planeClickCount = 0;
            launchSkyFlyby();
            showGoldBanner("✈ Captain's Clearance: Cleared for smooth checkout!");
        }
    }

    // easter egg 3: tapping the gold emv chip 5 times unlocks a secret lounge shimmer celebration
    private void handleChipEasterEggClick() {
        chipClickCount++;
        playCardSheen();
        if (chipClickCount >= 5) {
            chipClickCount = 0;
            spawnGoldSparkles(18);
            showGoldBanner("♫ First Class Lounge Easter Egg unlocked — enjoy complimentary virtual coffee!");
        }
    }

    // easter egg 5: ctrl+shift+t auto fills a valid demo card for quick testing or presentation
    private void triggerDemoCardShortcut() {
        selectMethod(METHOD_CARD);
        String validExpiry = YearMonth.now().plusYears(2).format(DateTimeFormatter.ofPattern("MM/yy"));
        cardNumberField.setText("4242-4242-4242-4242");
        cardExpiryField.setText(validExpiry);
    }

    private void launchSkyFlyby() {
        double w = Math.max(760.0, getWidth());
        double h = Math.max(500.0, getHeight());

        Label flyer = new Label("✈");
        flyer.setStyle("-fx-font-size: 28px; -fx-text-fill: #FACC15;");
        flyer.setRotate(-18.0);
        flyer.setLayoutX(-40.0);
        flyer.setLayoutY(h * 0.62);
        effectsLayer.getChildren().add(flyer);

        TranslateTransition fly = new TranslateTransition(Duration.millis(950.0), flyer);
        fly.setFromX(0.0);
        fly.setToX(w + 90.0);
        fly.setFromY(0.0);
        fly.setToY(-h * 0.42);
        fly.setInterpolator(Interpolator.EASE_IN);

        FadeTransition fade = new FadeTransition(Duration.millis(950.0), flyer);
        fade.setFromValue(0.95);
        fade.setToValue(0.0);

        ParallelTransition anim = new ParallelTransition(fly, fade);
        anim.setOnFinished(e -> effectsLayer.getChildren().remove(flyer));
        anim.play();
    }

    private void spawnGoldSparkles(int count) {
        double centerX = Math.max(380.0, getWidth() / 2.0);
        double centerY = Math.max(240.0, getHeight() / 2.0);
        Random rng = new Random();
        Color[] palette = {
                Color.web("#D4AF37"),
                Color.web("#FACC15"),
                Color.web("#FEF3C7"),
                Color.web("#38BDF8")
        };

        for (int i = 0; i < count; i++) {
            Label star = new Label(i % 2 == 0 ? "✦" : "●");
            star.setTextFill(palette[i % palette.length]);
            star.setStyle("-fx-font-size: " + (9 + rng.nextInt(8)) + "px;");
            star.setLayoutX(centerX + (rng.nextDouble() - 0.5) * 240.0);
            star.setLayoutY(centerY + (rng.nextDouble() - 0.5) * 80.0);
            effectsLayer.getChildren().add(star);

            TranslateTransition drift = new TranslateTransition(Duration.millis(700 + rng.nextInt(450)), star);
            drift.setByX((rng.nextDouble() - 0.5) * 190.0);
            drift.setByY(-70.0 - rng.nextDouble() * 120.0);
            drift.setInterpolator(Interpolator.EASE_OUT);

            FadeTransition fade = new FadeTransition(Duration.millis(700 + rng.nextInt(450)), star);
            fade.setFromValue(1.0);
            fade.setToValue(0.0);

            RotateTransition rot = new RotateTransition(Duration.millis(700 + rng.nextInt(450)), star);
            rot.setByAngle((rng.nextBoolean() ? 1 : -1) * (120 + rng.nextInt(180)));

            ParallelTransition pt = new ParallelTransition(drift, fade, rot);
            pt.setDelay(Duration.millis(rng.nextInt(140)));
            pt.setOnFinished(e -> effectsLayer.getChildren().remove(star));
            pt.play();
        }
    }

    private static void swapNodeWithFade(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
        if (visible) {
            node.setOpacity(0.0);
            FadeTransition ft = new FadeTransition(Duration.millis(180.0), node);
            ft.setFromValue(0.0);
            ft.setToValue(1.0);
            ft.play();
        }
    }

    private static void addHoverLift(Node node, double scale) {
        node.setOnMouseEntered(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(120.0), node);
            st.setToX(scale);
            st.setToY(scale);
            st.play();
        });
        node.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(120.0), node);
            st.setToX(1.0);
            st.setToY(1.0);
            st.play();
        });
    }

    private void showError(String message) {
        statusBanner.setText(message);
        statusBanner.setStyle(BANNER_ERROR_STYLE);
        statusBanner.setVisible(true);
        statusBanner.setManaged(true);
    }

    private void showSuccess(String message) {
        statusBanner.setText(message);
        statusBanner.setStyle(BANNER_SUCCESS_STYLE);
        statusBanner.setVisible(true);
        statusBanner.setManaged(true);
    }

    private void showGoldBanner(String message) {
        statusBanner.setText(message);
        statusBanner.setStyle(BANNER_GOLD_STYLE);
        statusBanner.setVisible(true);
        statusBanner.setManaged(true);
        PauseTransition keep = new PauseTransition(Duration.seconds(4.0));
        keep.setOnFinished(e -> {
            if (message.equals(statusBanner.getText())) {
                hideBanner();
            }
        });
        keep.play();
    }

    private void hideBanner() {
        statusBanner.setVisible(false);
        statusBanner.setManaged(false);
    }

    private static Group buildPaidStamp() {
        Circle outer = new Circle(30.0, Color.TRANSPARENT);
        outer.setStroke(PAID_GREEN);
        outer.setStrokeWidth(2.2);

        Circle inner = new Circle(25.0, Color.TRANSPARENT);
        inner.setStroke(PAID_GREEN);
        inner.setStrokeWidth(1.0);
        inner.setOpacity(0.75);

        Label text = new Label("PAID");
        text.setStyle("-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: #166534;");
        StackPane badge = new StackPane(outer, inner, text);
        badge.setMinSize(64.0, 64.0);
        badge.setPrefSize(64.0, 64.0);

        Group g = new Group(badge);
        g.setRotate(-14.0);
        g.setMouseTransparent(true);
        return g;
    }

    // draws a deterministic barcode on the invoice modal matching TicketView style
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
                bar.setFill(BARCODE_DARK);
                target.getChildren().add(bar);
            }
            x += barW + 1.4 + rng.nextInt(2) * 1.1;
        }
    }

    // css dashed border stretches cleanly to any container width without forcing overflow
    private static Region dashedDivider() {
        Region line = new Region();
        line.setMaxWidth(Double.MAX_VALUE);
        line.setMinHeight(1.0);
        line.setPrefHeight(1.0);
        line.setMaxHeight(1.0);
        line.setStyle("-fx-border-color: #CBD5E1; -fx-border-style: segments(5, 4); -fx-border-width: 1 0 0 0;");
        return line;
    }

    private static HBox priceRow(String labelText, Label valueLabel) {
        Label k = new Label(labelText);
        k.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        return priceRow(k, valueLabel);
    }

    private static HBox priceRow(Label keyLabel, Label valueLabel) {
        if (keyLabel.getStyle() == null || keyLabel.getStyle().isBlank()) {
            keyLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        }
        if (valueLabel.getStyle() == null || valueLabel.getStyle().isBlank()) {
            valueLabel.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        }
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(8.0, keyLabel, spacer, valueLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static VBox labeledField(String labelText, Node field) {
        Label label = new Label(labelText);
        label.setStyle(FIELD_LABEL_STYLE);
        return new VBox(4.0, label, field);
    }

    private static String formatMoney(double value) {
        return String.format(Locale.ROOT, "$%.2f", PricingService.round2(value));
    }
}
