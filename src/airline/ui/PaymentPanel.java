package airline.ui;

import airline.booking.Booking;
import airline.booking.Seat;
import airline.exceptions.InvalidInputException;
import airline.exceptions.PaymentFailedException;
import airline.flights.Flight;
import airline.payment.CardNetwork;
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
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PathTransition;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.event.EventHandler;
import javafx.geometry.Bounds;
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
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.CubicCurveTo;
import javafx.scene.shape.Line;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

public class PaymentPanel extends StackPane {

    public static final String METHOD_CARD = "CARD";
    public static final String METHOD_WALLET = "WALLET";
    public static final String METHOD_CASH = "CASH";

    // represents where the checkout plane is along the top flight tracker
    public enum CheckoutStage {
        BOARDING(0, "Boarding", 0.0),
        METHOD(1, "Method", 0.34),
        CLEARING(2, "Clearing", 0.68),
        CLEARED(3, "Cleared", 1.0);

        private final int index;
        private final String label;
        private final double progress;

        CheckoutStage(int index, String label, double progress) {
            this.index = index;
            this.label = label;
            this.progress = progress;
        }

        public int getIndex() {
            return index;
        }

        public String getLabel() {
            return label;
        }

        public double getProgress() {
            return progress;
        }
    }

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
                    + "-fx-padding: 13;";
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
                    + "-fx-font-size: 13.5px; -fx-background-radius: 9; -fx-padding: 10 18 10 18;";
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
                    + "-fx-border-radius: 14; -fx-border-width: 1.5; -fx-padding: 15;";
    private static final String VISA_CARD_STYLE =
            "-fx-background-color: linear-gradient(to bottom right, #0E1B4D, #1D4ED8, #102568); "
                    + "-fx-background-radius: 14; -fx-border-color: #E6C766; "
                    + "-fx-border-radius: 14; -fx-border-width: 1.6; -fx-padding: 15;";
    private static final String MASTERCARD_CARD_STYLE =
            "-fx-background-color: linear-gradient(to bottom right, #1C1216, #5A1620, #2A1610); "
                    + "-fx-background-radius: 14; -fx-border-color: #F79E1B; "
                    + "-fx-border-radius: 14; -fx-border-width: 1.6; -fx-padding: 15;";
    private static final String AMEX_CARD_STYLE =
            "-fx-background-color: linear-gradient(to bottom right, #0B3642, #1B7A8C, #0E4957); "
                    + "-fx-background-radius: 14; -fx-border-color: #CBD5E1; "
                    + "-fx-border-radius: 14; -fx-border-width: 1.6; -fx-padding: 15;";
    private static final String DISCOVER_CARD_STYLE =
            "-fx-background-color: linear-gradient(to bottom right, #1E293B, #334155, #9A3412); "
                    + "-fx-background-radius: 14; -fx-border-color: #FB923C; "
                    + "-fx-border-radius: 14; -fx-border-width: 1.6; -fx-padding: 15;";
    private static final String BLACK_GOLD_CARD_STYLE =
            "-fx-background-color: linear-gradient(to bottom right, #0A0A0D, #29220F, #0F0F14); "
                    + "-fx-background-radius: 14; -fx-border-color: #FACC15; "
                    + "-fx-border-radius: 14; -fx-border-width: 2.0; -fx-padding: 15;";

    private final PaymentManager paymentManager;
    private Booking currentBooking;
    private Passenger topUpPassenger;
    private double topUpAmount;
    private Invoice lastInvoice;
    private String selectedMethod = METHOD_CARD;
    private CheckoutStage currentStage = CheckoutStage.BOARDING;

    private Consumer<Invoice> onPaymentSuccess;
    private Runnable onTopUpSuccess;
    private Runnable onInvoiceClosed;
    private Runnable onBack;
    private Runnable onWalletChanged;

    // header and main shell controls
    private final VBox mainCard = new VBox();
    private final Rectangle headerShimmer = new Rectangle(110.0, 56.0);
    private final Label planeEmblem = new Label("✈");
    private final Label headerBookingBadge = new Label("NO BOOKING");
    private final Button backBtn = new Button("← Back");
    private final Label statusBanner = new Label();

    // 4-stage flight progress tracker with a little airplane that flies across stages
    private final Pane stageTrackPane = new Pane();
    private final Line stageBaseLine = new Line();
    private final Line stageActiveLine = new Line();
    private final StackPane stagePlaneBadge = buildStagePlaneBadge();
    private final Circle[] stageDots = new Circle[4];
    private final Label[] stageLabels = new Label[4];
    private final DoubleProperty stageProgressProp = new SimpleDoubleProperty(0.0);
    private Timeline activeStageAnim;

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
    private Timeline activeTotalRoll;

    // interactive credit card preview nodes
    private final StackPane creditCardVisual = new StackPane();
    private final VBox cardFrontFace = new VBox(10.0);
    private final VBox cardBackFace = new VBox(9.0);
    private final Pane cardWatermarkLayer = new Pane();
    private final Rectangle cardSheenBar = new Rectangle(75.0, CARD_H);
    private final HBox cardBrandLogoBox = new HBox(5.0);
    private final Label cardEditionBadge = new Label("AIRLINE PAY");
    private final Label cardNumberPreview = new Label("••••  ••••  ••••  ••••");
    private final Label cardHolderPreview = new Label("PASSENGER");
    private final Label cardExpiryPreview = new Label("MM/YY");
    private final Label cardBackHint = new Label("SIMULATED LUHN + EXPIRY VERIFICATION");
    private Timeline nfcPulseTimeline;
    private boolean cardFlipped = false;
    private boolean cardFlipping = false;
    private boolean goldenSkinActive = false;
    private CardNetwork displayedCardNetwork = null;
    private int demoCycleIndex = 0;

    // wallet preview nodes with rotating vault dial
    private final VBox walletPreviewCard = new VBox(9.0);
    private final Group vaultDial = buildVaultDial();
    private final Label walletCurrentLabel = new Label("$0.00");
    private final Label walletAfterLabel = new Label("$0.00");
    private final Label walletStatusLabel = new Label("-");
    private final ProgressBar walletCoverageBar = new ProgressBar(0.0);
    private Timeline activeWalletBarAnim;

    // cash preview nodes with spinning mario style coin and clickable ? block
    private final VBox cashPreviewCard = new VBox(7.0);
    private final StackPane marioCoinNode = buildGoldCoin(22.0);
    private final StackPane mysteryCoinBlock = buildMysteryBlock();
    private final Label cashRefLabel = new Label("Counter Reference: -");
    private final Label cashAmountLabel = new Label("$0.00");
    private Timeline marioCoinSpinAnim;
    private int mysteryBlockHits = 0;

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
    private final Label detectedBrandPill = new Label("Auto-detecting card...");
    private final StackPane miniVisaIcon = buildMiniNetworkIcon(CardNetwork.VISA);
    private final StackPane miniMcIcon = buildMiniNetworkIcon(CardNetwork.MASTERCARD);
    private final StackPane miniAmexIcon = buildMiniNetworkIcon(CardNetwork.AMEX);
    private final StackPane miniDiscoverIcon = buildMiniNetworkIcon(CardNetwork.DISCOVER);
    private final Label walletFormSummary = new Label();
    private final Button payButton = new Button("Complete Payment");

    // overlay layers for full-screen plane airshow, mario coins, confetti, and animated invoice receipt
    private final Pane effectsLayer = new Pane();
    private final StackPane invoiceModalHost = new StackPane();
    private final Rectangle modalBackdrop = new Rectangle();
    private final VBox invoicePrinterShell = new VBox(0.0);
    private final Circle printerLed = new Circle(4.5, Color.web("#22C55E"));
    private final Label printerStatusLbl = new Label("PRINTING RECEIPT\u2026");
    private final VBox invoiceModalCard = new VBox(10.0);
    private final Group paidStamp = buildPaidStamp();
    private final Rectangle invoiceShimmer = new Rectangle(95.0, 48.0);
    private final Label invoiceSubtitle = new Label("-");
    private final VBox invoiceReceiptBox = new VBox(10.0);
    private final TextArea invoiceReceiptArea = new TextArea();
    private final Pane invoiceBarcodePane = new Pane();

    // easter egg counters
    private int planeClickCount = 0;
    private int chipClickCount = 0;
    private int cardFlipCount = 0;
    private int vaultClickCount = 0;
    private boolean invoiceModalOpen = false;
    private boolean busyAnimating = false;
    private Scene attachedScene;
    private final EventHandler<KeyEvent> keyFilter;

    public PaymentPanel(PaymentManager paymentManager) {
        this(paymentManager, null);
    }

    public PaymentPanel(PaymentManager paymentManager, Passenger topUpPassenger, double topUpAmount) {
        this(paymentManager, (Booking) null);
        setWalletTopUp(topUpPassenger, topUpAmount);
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

        // clip effects layer to panel bounds so full screen plane and coin arcs never push scrollbars
        effectsLayer.setMouseTransparent(true);
        effectsLayer.setPickOnBounds(false);
        effectsLayer.setMinSize(0.0, 0.0);
        effectsLayer.setPrefSize(0.0, 0.0);
        Rectangle fxClip = new Rectangle();
        fxClip.widthProperty().bind(widthProperty());
        fxClip.heightProperty().bind(heightProperty());
        effectsLayer.setClip(fxClip);

        // wrapper centers the card and holds its drop shadow so ScrollPane never clips or pushes the card off screen
        StackPane scrollContent = new StackPane(mainCard);
        scrollContent.setAlignment(Pos.CENTER);
        scrollContent.setPadding(new Insets(18.0));

        ScrollPane scroll = new ScrollPane(scrollContent);
        scroll.setMinSize(0.0, 0.0);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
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

    // delegates card brand detection to CardNetwork in airline.payment so ui and payment model share one rule
    public static String detectCardNetwork(String rawCardNumber) {
        CardNetwork network = CardNetwork.detect(rawCardNumber);
        return network == CardNetwork.UNKNOWN ? "SKY CARD" : network.name();
    }

    // formats partial or full card digits (4-6-5 for amex, 4-4-4-4 for all other cards)
    public static String formatCardPreview(String rawCardNumber) {
        String digits = rawCardNumber == null ? "" : rawCardNumber.replaceAll("\\D", "");
        if (CardNetwork.detect(digits) == CardNetwork.AMEX) {
            if (digits.length() > 15) {
                digits = digits.substring(0, 15);
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 15; i++) {
                if (i == 4 || i == 10) {
                    sb.append("  ");
                }
                sb.append(i < digits.length() ? digits.charAt(i) : '•');
            }
            return sb.toString();
        }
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

    public CheckoutStage getCurrentStage() {
        return currentStage;
    }

    public void setOnPaymentSuccess(Consumer<Invoice> onPaymentSuccess) {
        this.onPaymentSuccess = onPaymentSuccess;
    }

    // lets MainFrame open the boarding pass after the user closes the invoice modal instead of overlapping both
    public void setOnInvoiceClosed(Runnable onInvoiceClosed) {
        this.onInvoiceClosed = onInvoiceClosed;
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

    public void setOnTopUpSuccess(Runnable onTopUpSuccess) {
        this.onTopUpSuccess = onTopUpSuccess;
    }

    public void applyTheme(Theme theme) {
        if (theme != null) {
            setStyle(theme.rootGradientStyle());
        }
    }

    private boolean isTopUpMode() {
        return currentBooking == null && topUpPassenger != null && topUpAmount > 0.0;
    }

    public void setWalletTopUp(Passenger passenger, double amount) {
        if (passenger == null) {
            throw new InvalidInputException("Passenger cannot be null for wallet top-up.");
        }
        if (!Double.isFinite(amount) || amount <= 0.0) {
            throw new InvalidInputException("Top-up amount must be greater than zero.");
        }
        this.currentBooking = null;
        this.topUpPassenger = passenger;
        this.topUpAmount = PricingService.round2(amount);
        hideBanner();
        walletTabBtn.setDisable(true);
        selectMethod(METHOD_CARD);
        refreshTopUpDetails();
        playHeaderShimmer();
        flyStagePlaneTo(CheckoutStage.METHOD, true);
    }

    public void setBooking(Booking booking) {
        this.topUpPassenger = null;
        this.topUpAmount = 0.0;
        walletTabBtn.setDisable(false);
        this.currentBooking = booking;
        hideBanner();
        refreshBookingDetails();
        playHeaderShimmer();
        flyStagePlaneTo(booking == null ? CheckoutStage.BOARDING : CheckoutStage.METHOD, true);
    }

    public void selectMethod(String methodType) {
        String normalized = methodType == null ? METHOD_CARD : methodType.trim().toUpperCase(Locale.ROOT);
        if (!METHOD_CARD.equals(normalized) && !METHOD_WALLET.equals(normalized) && !METHOD_CASH.equals(normalized)) {
            normalized = METHOD_CARD;
        }
        if (isTopUpMode() && METHOD_WALLET.equals(normalized)) {
            normalized = METHOD_CARD;
        }
        boolean changed = !normalized.equals(this.selectedMethod);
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

        // toggle idle animations so only the active payment method animates
        if (METHOD_CASH.equals(normalized)) {
            if (marioCoinSpinAnim != null) {
                marioCoinSpinAnim.play();
            }
            if (changed) {
                // short pause lets javafx lay out the newly visible ? block before launching the coin from its center
                PauseTransition waitLayout = new PauseTransition(Duration.millis(90.0));
                waitLayout.setOnFinished(e -> {
                    if (METHOD_CASH.equals(selectedMethod)) {
                        popSingleMarioCoin(mysteryCoinBlock, "+CASH");
                    }
                });
                waitLayout.play();
            }
        } else if (marioCoinSpinAnim != null) {
            marioCoinSpinAnim.pause();
        }

        if (METHOD_CARD.equals(normalized)) {
            if (nfcPulseTimeline != null) {
                nfcPulseTimeline.play();
            }
            if (changed) {
                playCardSheen();
            }
        } else if (nfcPulseTimeline != null) {
            nfcPulseTimeline.pause();
        }

        if (METHOD_WALLET.equals(normalized) && changed) {
            spinVaultDial(180.0, 380.0);
        }

        if (changed && currentBooking != null && !busyAnimating) {
            flyStagePlaneTo(CheckoutStage.METHOD, true);
        }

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
        VBox flightStepper = buildFlightStageTracker();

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
        body.setPadding(new Insets(14.0, 18.0, 18.0, 18.0));

        mainCard.getChildren().addAll(header, flightStepper, body);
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

        // easter egg: clicking the plane emblem 3 times launches a full-screen aerobatic flyby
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

    // builds the 4-checkpoint flight runway strip where a little plane taxis across each payment stage
    private VBox buildFlightStageTracker() {
        VBox strip = new VBox(2.0);
        strip.setPadding(new Insets(7.0, 22.0, 6.0, 22.0));
        strip.setStyle("-fx-background-color: #13294B; -fx-border-color: #243F68; -fx-border-width: 0 0 1 0;");

        stageTrackPane.setMinHeight(28.0);
        stageTrackPane.setPrefHeight(28.0);
        stageTrackPane.setMaxHeight(28.0);
        stageTrackPane.setMinWidth(0.0);

        stageBaseLine.setStartX(16.0);
        stageBaseLine.setStartY(14.0);
        stageBaseLine.setEndY(14.0);
        stageBaseLine.setStroke(Color.web("#33537F"));
        stageBaseLine.setStrokeWidth(2.0);
        stageBaseLine.getStrokeDashArray().setAll(5.0, 5.0);

        stageActiveLine.setStartX(16.0);
        stageActiveLine.setStartY(14.0);
        stageActiveLine.setEndY(14.0);
        stageActiveLine.setStroke(Color.web("#D4AF37"));
        stageActiveLine.setStrokeWidth(2.6);

        stagePlaneBadge.setLayoutY(1.0);
        stagePlaneBadge.setMouseTransparent(true);

        stageTrackPane.getChildren().addAll(stageBaseLine, stageActiveLine);

        CheckoutStage[] stages = CheckoutStage.values();
        HBox labelsRow = new HBox();
        labelsRow.setAlignment(Pos.CENTER);

        for (int i = 0; i < stages.length; i++) {
            Circle dot = new Circle(4.5, Color.web("#1E3A5F"));
            dot.setStroke(Color.web("#64748B"));
            dot.setStrokeWidth(1.4);
            dot.setCenterY(14.0);
            stageDots[i] = dot;
            stageTrackPane.getChildren().add(dot);

            Label lbl = new Label((i + 1) + ". " + stages[i].getLabel());
            lbl.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #94A3B8;");
            lbl.setMaxWidth(Double.MAX_VALUE);
            if (i == 0) {
                lbl.setAlignment(Pos.CENTER_LEFT);
            } else if (i == stages.length - 1) {
                lbl.setAlignment(Pos.CENTER_RIGHT);
            } else {
                lbl.setAlignment(Pos.CENTER);
            }
            HBox.setHgrow(lbl, Priority.ALWAYS);
            stageLabels[i] = lbl;
            labelsRow.getChildren().add(lbl);
        }
        stageTrackPane.getChildren().add(stagePlaneBadge);

        // recompute dot and plane positions whenever the window resizes or progress animates
        Runnable syncTrack = this::layoutFlightTrack;
        stageTrackPane.widthProperty().addListener((obs, o, n) -> syncTrack.run());
        stageProgressProp.addListener((obs, o, n) -> syncTrack.run());

        strip.getChildren().addAll(stageTrackPane, labelsRow);
        return strip;
    }

    private void layoutFlightTrack() {
        double w = stageTrackPane.getWidth();
        if (w <= 40.0) {
            return;
        }
        double startX = 16.0;
        double endX = w - 16.0;
        double span = Math.max(1.0, endX - startX);
        double progress = Math.max(0.0, Math.min(1.0, stageProgressProp.get()));

        stageBaseLine.setStartX(startX);
        stageBaseLine.setEndX(endX);

        double planeX = startX + span * progress;
        stageActiveLine.setStartX(startX);
        stageActiveLine.setEndX(planeX);

        stagePlaneBadge.setLayoutX(planeX - 13.0);

        CheckoutStage[] stages = CheckoutStage.values();
        for (int i = 0; i < stages.length; i++) {
            stageDots[i].setCenterX(startX + span * stages[i].getProgress());
        }
    }

    // animates the stage plane gliding smoothly to the new stage with a brief climb tilt and gold pulse
    private void flyStagePlaneTo(CheckoutStage target, boolean spawnPuff) {
        this.currentStage = target;
        if (activeStageAnim != null) {
            activeStageAnim.stop();
        }

        double from = stageProgressProp.get();
        double to = target.getProgress();
        boolean forward = to >= from;

        stagePlaneBadge.setRotate(forward ? -12.0 : 12.0);
        stagePlaneBadge.setVisible(true);

        activeStageAnim = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(stageProgressProp, from)),
                new KeyFrame(Duration.millis(420.0),
                        new KeyValue(stageProgressProp, to, Interpolator.EASE_BOTH)));
        activeStageAnim.setOnFinished(e -> {
            RotateTransition levelOut = new RotateTransition(Duration.millis(140.0), stagePlaneBadge);
            levelOut.setToAngle(0.0);
            levelOut.play();
            updateStageHighlight(target);
            if (spawnPuff) {
                pulseStageDot(target.getIndex());
            }
        });
        updateStageHighlight(target);
        activeStageAnim.play();
    }

    private void updateStageHighlight(CheckoutStage active) {
        for (int i = 0; i < stageDots.length; i++) {
            if (i < active.getIndex()) {
                stageDots[i].setFill(Color.web("#D4AF37"));
                stageDots[i].setStroke(Color.web("#FEF3C7"));
                stageLabels[i].setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #E6C766;");
            } else if (i == active.getIndex()) {
                Color fill = active == CheckoutStage.CLEARED ? Color.web("#22C55E") : Color.web("#FACC15");
                stageDots[i].setFill(fill);
                stageDots[i].setStroke(Color.WHITE);
                stageLabels[i].setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");
            } else {
                stageDots[i].setFill(Color.web("#1E3A5F"));
                stageDots[i].setStroke(Color.web("#64748B"));
                stageLabels[i].setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
            }
        }
    }

    private void pulseStageDot(int idx) {
        Circle dot = stageDots[idx];
        ScaleTransition pop = new ScaleTransition(Duration.millis(140.0), dot);
        pop.setFromX(1.0);
        pop.setFromY(1.0);
        pop.setToX(1.65);
        pop.setToY(1.65);
        pop.setAutoReverse(true);
        pop.setCycleCount(2);
        pop.play();
    }

    // brief turbulence animation on the stage plane when a payment fails
    private void playStageTurbulenceAbort() {
        RotateTransition rock1 = new RotateTransition(Duration.millis(70.0), stagePlaneBadge);
        rock1.setToAngle(-24.0);
        RotateTransition rock2 = new RotateTransition(Duration.millis(70.0), stagePlaneBadge);
        rock2.setToAngle(24.0);
        RotateTransition rock3 = new RotateTransition(Duration.millis(70.0), stagePlaneBadge);
        rock3.setToAngle(0.0);
        SequentialTransition turbulence = new SequentialTransition(rock1, rock2, rock3);
        turbulence.setOnFinished(e -> flyStagePlaneTo(CheckoutStage.METHOD, false));
        turbulence.play();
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
        VBox card = new VBox(7.0);
        card.setStyle(SUB_CARD_STYLE);

        Label section = new Label("FARE BREAKDOWN");
        section.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #9A7B2C;");

        routeLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        flightMetaLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #475569;");
        flightMetaLabel.setWrapText(true);

        passengerTierBadge.setStyle(
                "-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #0F2347; "
                        + "-fx-background-color: #E6C766; -fx-background-radius: 6; -fx-padding: 3 8 3 8;");
        passengerTierBadge.setCursor(Cursor.HAND);
        // clicking the tier badge spawns tiny gold stars for vip and frequent flyer members
        passengerTierBadge.setOnMouseClicked(e -> {
            if (currentBooking != null
                    && paymentManager.getPricingService().getDiscountRate(currentBooking.getPassenger()) > 0.0) {
                spawnGoldSparkles(12);
                showGoldBanner("✦ Loyalty perk active! Your tier discount is applied automatically.");
            }
        });

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);
        HBox routeHeader = new HBox(8.0, routeLabel, topSpacer, passengerTierBadge);
        routeHeader.setAlignment(Pos.CENTER_LEFT);

        Region dash1 = dashedDivider();
        Region dash2 = dashedDivider();

        discountValue.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #166534;");
        totalValue.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 19px; "
                + "-fx-font-weight: bold; -fx-text-fill: #0F2347;");

        Label totalCaption = new Label("TOTAL DUE");
        totalCaption.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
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
        creditCardVisual.setEffect(new DropShadow(18.0, 0.0, 7.0, Color.rgb(15, 23, 42, 0.35)));

        // front face of the interactive card
        cardFrontFace.setMinSize(CARD_W, CARD_H);
        cardFrontFace.setPrefSize(CARD_W, CARD_H);
        cardFrontFace.setMaxSize(CARD_W, CARD_H);
        cardFrontFace.setStyle(NAVY_CARD_FACE_STYLE);

        cardEditionBadge.setStyle(
                "-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");
        cardBrandLogoBox.setAlignment(Pos.CENTER_RIGHT);
        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);
        HBox cardTopRow = new HBox(8.0, cardEditionBadge, topSpacer, cardBrandLogoBox);
        cardTopRow.setAlignment(Pos.CENTER_LEFT);
        applyCardNetworkVisuals(CardNetwork.UNKNOWN, false, false);

        // emv gold chip with a hidden 5-click lounge easter egg
        Rectangle chip = new Rectangle(38.0, 26.0);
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

        // animated contactless nfc waves pulsing gently next to the gold chip
        Pane nfcWaves = buildAnimatedNfcWaves();
        Label flipTip = new Label("click card to flip");
        flipTip.setStyle("-fx-font-size: 9.5px; -fx-text-fill: #94A3B8;");
        HBox chipRow = new HBox(10.0, chip, nfcWaves, flipTip);
        chipRow.setAlignment(Pos.CENTER_LEFT);

        cardNumberPreview.setStyle(
                "-fx-font-family: 'Consolas', monospace; -fx-font-size: 15px; "
                        + "-fx-font-weight: bold; -fx-text-fill: #F8FAFC;");

        Label holderCap = new Label("CARDHOLDER");
        holderCap.setStyle("-fx-font-size: 8.5px; -fx-text-fill: #94A3B8;");
        cardHolderPreview.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #F8FAFC;");

        Label expCap = new Label("EXPIRES");
        expCap.setStyle("-fx-font-size: 8.5px; -fx-text-fill: #94A3B8;");
        cardExpiryPreview.setStyle(
                "-fx-font-family: 'Consolas', monospace; -fx-font-size: 12px; "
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

        Rectangle magStripe = new Rectangle(CARD_W - 32.0, 30.0, Color.web("#020617"));
        magStripe.setArcWidth(4.0);
        magStripe.setArcHeight(4.0);

        HBox sigStrip = new HBox();
        sigStrip.setAlignment(Pos.CENTER_RIGHT);
        sigStrip.setPadding(new Insets(5.0, 10.0, 5.0, 10.0));
        sigStrip.setStyle("-fx-background-color: #FDF9F0; -fx-background-radius: 5;");
        Label sigText = new Label("AUTHORIZED · SECURE");
        sigText.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 10.5px; "
                + "-fx-font-style: italic; -fx-text-fill: #0F2347;");
        sigStrip.getChildren().add(sigText);

        cardBackHint.setStyle("-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-text-fill: #E6C766;");
        Label flipBackTip = new Label("Click card again to return to front");
        flipBackTip.setStyle("-fx-font-size: 9.5px; -fx-text-fill: #CBD5E1;");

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

        // decorative subtle geometric watermark unique to each card brand
        cardWatermarkLayer.setMinSize(CARD_W, CARD_H);
        cardWatermarkLayer.setPrefSize(CARD_W, CARD_H);
        cardWatermarkLayer.setMaxSize(CARD_W, CARD_H);
        cardWatermarkLayer.setMouseTransparent(true);

        StackPane frontWithArt = new StackPane(cardFrontFace, cardWatermarkLayer);
        frontWithArt.visibleProperty().bind(cardFrontFace.visibleProperty());

        StackPane cardInner = new StackPane(frontWithArt, cardBackFace, cardSheenBar);
        cardInner.setClip(cardClip);
        creditCardVisual.getChildren().add(cardInner);

        creditCardVisual.setOnMouseClicked(e -> flipCreditCardVisual());
        addHoverLift(creditCardVisual, 1.02);
    }

    private Pane buildAnimatedNfcWaves() {
        Pane box = new Pane();
        box.setMinSize(22.0, 22.0);
        box.setPrefSize(22.0, 22.0);
        box.setMaxSize(22.0, 22.0);

        Arc a1 = nfcArc(5.0);
        Arc a2 = nfcArc(9.0);
        Arc a3 = nfcArc(13.0);
        box.getChildren().addAll(a1, a2, a3);

        nfcPulseTimeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(a1.opacityProperty(), 0.25),
                        new KeyValue(a2.opacityProperty(), 0.25),
                        new KeyValue(a3.opacityProperty(), 0.25)),
                new KeyFrame(Duration.millis(300.0), new KeyValue(a1.opacityProperty(), 1.0)),
                new KeyFrame(Duration.millis(600.0),
                        new KeyValue(a1.opacityProperty(), 0.4),
                        new KeyValue(a2.opacityProperty(), 1.0)),
                new KeyFrame(Duration.millis(900.0),
                        new KeyValue(a2.opacityProperty(), 0.4),
                        new KeyValue(a3.opacityProperty(), 1.0)),
                new KeyFrame(Duration.millis(1400.0), new KeyValue(a3.opacityProperty(), 0.25)));
        nfcPulseTimeline.setCycleCount(Animation.INDEFINITE);
        nfcPulseTimeline.play();
        return box;
    }

    private static Arc nfcArc(double radius) {
        Arc arc = new Arc(3.0, 11.0, radius, radius, -42.0, 84.0);
        arc.setType(ArcType.OPEN);
        arc.setFill(Color.TRANSPARENT);
        arc.setStroke(Color.web("#E6C766"));
        arc.setStrokeWidth(1.5);
        return arc;
    }

    private void buildWalletPreview() {
        walletPreviewCard.setMinSize(CARD_W, CARD_H);
        walletPreviewCard.setPrefSize(CARD_W, CARD_H);
        walletPreviewCard.setMaxSize(CARD_W, CARD_H);
        walletPreviewCard.setStyle(NAVY_CARD_FACE_STYLE);
        walletPreviewCard.setEffect(new DropShadow(18.0, 0.0, 7.0, Color.rgb(15, 23, 42, 0.35)));

        Label header = new Label("PASSENGER WALLET VAULT");
        header.setStyle("-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");

        // clicking the gold vault dial spins it like a combination safe as a fun interaction
        vaultDial.setCursor(Cursor.HAND);
        vaultDial.setOnMouseClicked(e -> {
            vaultClickCount++;
            spinVaultDial(360.0, 420.0);
            if (vaultClickCount == 3) {
                vaultClickCount = 0;
                spawnGoldSparkles(12);
                showGoldBanner("🔐 Vault Safe Cracked! (Don't worry, your miles & balance are safe.)");
            }
        });

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);
        HBox topRow = new HBox(8.0, new VBox(3.0, header, walletCurrentLabel), topSpacer, vaultDial);
        topRow.setAlignment(Pos.CENTER_LEFT);

        walletCurrentLabel.setStyle(
                "-fx-font-family: 'Consolas', monospace; -fx-font-size: 23px; "
                        + "-fx-font-weight: bold; -fx-text-fill: #F8FAFC;");

        walletCoverageBar.setMaxWidth(Double.MAX_VALUE);
        walletCoverageBar.setPrefHeight(9.0);
        walletCoverageBar.setStyle("-fx-accent: #D4AF37;");

        walletAfterLabel.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #E6C766;");
        walletStatusLabel.setStyle("-fx-font-size: 10.5px; -fx-text-fill: #CBD5E1;");
        walletStatusLabel.setWrapText(true);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        walletPreviewCard.getChildren().addAll(
                topRow, walletCoverageBar, spacer, walletAfterLabel, walletStatusLabel);
    }

    // builds the cash cashier voucher with an animated 3d spinning mario gold coin and clickable ? block
    private void buildCashPreview() {
        cashPreviewCard.setMinSize(CARD_W, CARD_H);
        cashPreviewCard.setPrefSize(CARD_W, CARD_H);
        cashPreviewCard.setMaxSize(CARD_W, CARD_H);
        cashPreviewCard.setStyle(
                "-fx-background-color: #FDF9F0; -fx-background-radius: 14; "
                        + "-fx-border-color: #D4AF37; -fx-border-radius: 14; -fx-border-width: 1.6; "
                        + "-fx-padding: 14;");
        cashPreviewCard.setEffect(new DropShadow(18.0, 0.0, 7.0, Color.rgb(15, 23, 42, 0.28)));

        Label title = new Label("AIRPORT CASHIER VOUCHER");
        title.setStyle("-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-text-fill: #9A7B2C;");

        cashRefLabel.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 11.5px; "
                + "-fx-font-weight: bold; -fx-text-fill: #0F2347;");
        cashAmountLabel.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 22px; "
                + "-fx-font-weight: bold; -fx-text-fill: #0F2347;");

        // continuous 3d coin flip illusion using scaleX oscillation + gentle hover bob
        marioCoinSpinAnim = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(marioCoinNode.scaleXProperty(), 1.0, Interpolator.EASE_BOTH),
                        new KeyValue(marioCoinNode.translateYProperty(), 0.0, Interpolator.EASE_BOTH)),
                new KeyFrame(Duration.millis(420.0),
                        new KeyValue(marioCoinNode.scaleXProperty(), 0.12, Interpolator.EASE_BOTH),
                        new KeyValue(marioCoinNode.translateYProperty(), -5.0, Interpolator.EASE_BOTH)),
                new KeyFrame(Duration.millis(840.0),
                        new KeyValue(marioCoinNode.scaleXProperty(), 1.0, Interpolator.EASE_BOTH),
                        new KeyValue(marioCoinNode.translateYProperty(), 0.0, Interpolator.EASE_BOTH)));
        marioCoinSpinAnim.setCycleCount(Animation.INDEFINITE);

        marioCoinNode.setCursor(Cursor.HAND);
        marioCoinNode.setOnMouseClicked(e -> popSingleMarioCoin(marioCoinNode, "+$100"));

        mysteryCoinBlock.setCursor(Cursor.HAND);
        mysteryCoinBlock.setOnMouseClicked(e -> handleMysteryBlockHit());

        HBox arcadeCluster = new HBox(10.0, marioCoinNode, mysteryCoinBlock);
        arcadeCluster.setAlignment(Pos.CENTER);

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);
        HBox headerRow = new HBox(8.0,
                new VBox(3.0, title, cashRefLabel, cashAmountLabel),
                topSpacer,
                arcadeCluster);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        Region perf = dashedDivider();
        Label note = new Label("Tap the spinning coin or '?' block! Settles instantly at airport desk.");
        note.setStyle("-fx-font-size: 10.5px; -fx-text-fill: #475569;");
        note.setWrapText(true);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        cashPreviewCard.getChildren().addAll(headerRow, spacer, perf, note);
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

        payButton.setStyle(PAY_BTN_STYLE);
        payButton.setMaxWidth(Double.MAX_VALUE);
        payButton.setCursor(Cursor.HAND);
        payButton.setOnAction(e -> handlePayAction());
        addHoverLift(payButton, 1.015);

        Label shortcutHint = new Label("Tip: Click card to flip · Tap '?' in Cash · Ctrl+Shift+T demo card");
        shortcutHint.setStyle("-fx-font-size: 10px; -fx-text-fill: #64748B;");
        shortcutHint.setWrapText(true);

        col.getChildren().addAll(chooseLabel, methodTabs, formHost, payButton, shortcutHint);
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
        detectedBrandPill.setStyle(
                "-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #475569; "
                        + "-fx-background-color: #EFE8D6; -fx-background-radius: 6; -fx-padding: 2 8 2 8;");

        HBox miniBrandStrip = new HBox(6.0, miniVisaIcon, miniMcIcon, miniAmexIcon, miniDiscoverIcon);
        miniBrandStrip.setAlignment(Pos.CENTER_LEFT);
        Region stripSpacer = new Region();
        HBox.setHgrow(stripSpacer, Priority.ALWAYS);
        HBox detectedBar = new HBox(8.0, miniBrandStrip, stripSpacer, detectedBrandPill);
        detectedBar.setAlignment(Pos.CENTER_LEFT);

        cardNumberField.setPromptText("Enter Visa (4...), Mastercard (51-55), Amex (34/37)...");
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
                "Auto-detects card artwork from prefix · Validated by Validator.validateCard (Luhn + MM/YY).");
        simulatedNote.setStyle("-fx-font-size: 10.5px; -fx-text-fill: #64748B;");
        simulatedNote.setWrapText(true);

        VBox cardNumberBlock = new VBox(5.0, detectedBar, cardNumberField);

        cardForm.getChildren().addAll(
                labeledField("Card Number", cardNumberBlock),
                labeledField("Expiry Date (MM/YY)", cardExpiryField),
                simulatedNote);

        updateMiniNetworkStrip(CardNetwork.UNKNOWN);
    }

    private void buildWalletForm() {
        walletFormSummary.setStyle("-fx-font-size: 12px; -fx-text-fill: #334155;");
        walletFormSummary.setWrapText(true);

        Label walletRule = new Label(
                "WalletPayment withdraws directly from your Passenger wallet balance and refunds right back to it if cancelled.");
        walletRule.setStyle("-fx-font-size: 10.5px; -fx-text-fill: #64748B;");
        walletRule.setWrapText(true);

        walletForm.setStyle(SUB_CARD_STYLE);
        walletForm.getChildren().addAll(walletFormSummary, walletRule);
    }

    private void buildCashForm() {
        Label heading = new Label("Pay with Cash");
        heading.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");

        Label body = new Label(
                "No card details or wallet balance required. Confirming below records a CASH payment and launches a Mario coin celebration + instant invoice.");
        body.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569;");
        body.setWrapText(true);

        cashForm.setStyle(SUB_CARD_STYLE);
        cashForm.getChildren().addAll(heading, body);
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

        Label modalTitle = new Label("✈ OFFICIAL PAYMENT RECEIPT");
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

        invoiceSubtitle.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #64748B;");

        invoiceReceiptBox.setStyle(
                "-fx-background-color: #FFFFFF; -fx-background-radius: 10; "
                        + "-fx-border-color: #E2D9C2; -fx-border-radius: 10; -fx-border-width: 1.2; "
                        + "-fx-padding: 16;");
        invoiceReceiptBox.setMaxWidth(Double.MAX_VALUE);

        StackPane receiptStack = new StackPane(invoiceReceiptBox, paidStamp);
        StackPane.setAlignment(paidStamp, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(paidStamp, new Insets(0.0, 14.0, 10.0, 0.0));

        invoiceBarcodePane.setMinSize(340.0, 34.0);
        invoiceBarcodePane.setPrefSize(340.0, 34.0);
        invoiceBarcodePane.setMaxSize(340.0, 34.0);

        Button doneBtn = new Button("Continue to Boarding Pass  \u2192");
        doneBtn.setStyle(PAY_BTN_STYLE);
        doneBtn.setMaxWidth(Double.MAX_VALUE);
        doneBtn.setCursor(Cursor.HAND);
        doneBtn.setOnAction(e -> closeInvoiceOverlay());

        VBox modalBody = new VBox(12.0, receiptStack, invoiceBarcodePane, invoiceSubtitle, doneBtn);
        modalBody.setAlignment(Pos.CENTER);
        modalBody.setPadding(new Insets(14.0, 18.0, 16.0, 18.0));

        invoiceModalCard.getChildren().addAll(modalHeader, modalBody);

        // Thermal printer housing at the top of the modal; receipt paper feeds downward out of its slot
        VBox printerHead = buildReceiptPrinterHead();
        StackPane paperTray = new StackPane(invoiceModalCard);
        paperTray.setAlignment(Pos.TOP_CENTER);
        paperTray.setPadding(new Insets(0.0, 12.0, 14.0, 12.0));
        Rectangle paperClip = new Rectangle();
        paperClip.widthProperty().bind(paperTray.widthProperty());
        paperClip.heightProperty().bind(paperTray.heightProperty().add(40.0));
        paperTray.setClip(paperClip);

        invoicePrinterShell.getChildren().setAll(printerHead, paperTray);
        invoicePrinterShell.setAlignment(Pos.TOP_CENTER);
        invoicePrinterShell.setMaxWidth(520.0);
        invoicePrinterShell.setMaxHeight(USE_PREF_SIZE);
        invoicePrinterShell.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);

        // scrollable host lets the invoice modal still fit cleanly even inside short windows
        StackPane modalCenter = new StackPane(invoicePrinterShell);
        modalCenter.setAlignment(Pos.CENTER);
        modalCenter.setPadding(new Insets(12.0));
        modalCenter.setPickOnBounds(false);

        ScrollPane modalScroll = new ScrollPane(modalCenter);
        modalScroll.setMinSize(0.0, 0.0);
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

    private VBox buildReceiptPrinterHead() {
        Label brand = new Label("AIRLINE THERMAL PRINTER \u00B7 T-800");
        brand.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 10px; "
                + "-fx-font-weight: bold; -fx-text-fill: #94A3B8;");

        printerLed.setEffect(new DropShadow(8.0, Color.web("#22C55E")));
        printerStatusLbl.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 10px; "
                + "-fx-font-weight: bold; -fx-text-fill: #86EFAC;");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox topRow = new HBox(8.0, brand, sp, printerLed, printerStatusLbl);
        topRow.setAlignment(Pos.CENTER_LEFT);
        topRow.setPadding(new Insets(10.0, 16.0, 8.0, 16.0));

        // Dark recessed paper exit slot
        Region slot = new Region();
        slot.setPrefHeight(9.0);
        slot.setMaxWidth(Double.MAX_VALUE);
        slot.setStyle("-fx-background-color: #020617; -fx-background-radius: 5; "
                + "-fx-border-color: #334155; -fx-border-radius: 5; -fx-border-width: 1;");
        HBox slotWrap = new HBox(slot);
        HBox.setHgrow(slot, Priority.ALWAYS);
        slotWrap.setPadding(new Insets(0.0, 14.0, 10.0, 14.0));

        VBox head = new VBox(0.0, topRow, slotWrap);
        head.setMinWidth(504.0);
        head.setPrefWidth(504.0);
        head.setMaxWidth(504.0);
        head.setStyle("-fx-background-color: linear-gradient(to bottom, #1E293B, #0F172A); "
                + "-fx-background-radius: 14; -fx-border-color: #334155; -fx-border-radius: 14; "
                + "-fx-border-width: 1.4;");
        head.setEffect(new DropShadow(22.0, 0.0, 8.0, Color.rgb(0, 0, 0, 0.50)));
        return head;
    }

    private void handlePayAction() {
        if (busyAnimating) {
            return;
        }
        hideBanner();

        if (isTopUpMode()) {
            handleTopUpPayAction();
            return;
        }

        if (currentBooking == null) {
            showError("No booking is currently loaded for payment.");
            playShake(mainCard);
            return;
        }

        // move the stage plane to stage 3 (Clearing) right as we process the payment
        flyStagePlaneTo(CheckoutStage.CLEARING, true);
        double previousWallet = currentBooking.getPassenger().getWalletBalance();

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
            playStageTurbulenceAbort();
            if (METHOD_WALLET.equals(selectedMethod)) {
                playVaultJamShake();
            }
            playShake(METHOD_CARD.equals(selectedMethod) ? creditCardVisual
                    : METHOD_WALLET.equals(selectedMethod) ? walletPreviewCard : formHost);
            refreshWalletView();
            return;
        }

        lastInvoice = created[0];
        // confirm the booking & persist immediately before starting animations so closing/leaving cannot lose it
        if (onPaymentSuccess != null) {
            onPaymentSuccess.accept(lastInvoice);
        }
        if (METHOD_WALLET.equals(selectedMethod)) {
            animateWalletBalanceRoll(previousWallet, currentBooking.getPassenger().getWalletBalance());
            if (onWalletChanged != null) {
                onWalletChanged.run();
            }
        }
        refreshWalletView();
        playMethodCelebrationAndVictoryFlight(lastInvoice);
    }

    private void handleTopUpPayAction() {
        flyStagePlaneTo(CheckoutStage.CLEARING, true);
        boolean succeeded = UiErrors.run(() -> {
            Payment payment = METHOD_CASH.equals(selectedMethod)
                    ? new CashPayment(topUpPassenger)
                    : new CreditCardPayment(topUpPassenger, cardNumberField.getText(), cardExpiryField.getText());
            payment.processPayment(topUpAmount);
        });

        if (!succeeded) {
            showError("Top-up payment was declined. Please check your payment details and try again.");
            playStageTurbulenceAbort();
            playShake(METHOD_CARD.equals(selectedMethod) ? creditCardVisual : formHost);
            return;
        }

        topUpPassenger.deposit(topUpAmount);
        payButton.setDisable(true);
        backBtn.setText("\u2713 Done \u2014 Return");
        flightMetaLabel.setText(String.format(
                Locale.ROOT,
                "%s  \u00B7  New Wallet Balance: %s",
                topUpPassenger.getName(),
                formatMoney(topUpPassenger.getWalletBalance())));
        flyStagePlaneTo(CheckoutStage.CLEARED, true);
        showSuccess(String.format(
                Locale.ROOT,
                "Payment approved! Added %s to your wallet (New balance: %s).",
                formatMoney(topUpAmount),
                formatMoney(topUpPassenger.getWalletBalance())));
        if (onWalletChanged != null) {
            onWalletChanged.run();
        }
        if (onTopUpSuccess != null) {
            onTopUpSuccess.run();
        }
    }

    private void refreshTopUpDetails() {
        payButton.setDisable(false);
        backBtn.setText("\u2190 Back");
        headerBookingBadge.setText("WALLET TOP-UP");
        routeLabel.setText("Add Funds to Wallet");
        flightMetaLabel.setText(String.format(
                Locale.ROOT,
                "%s  \u00B7  Current Balance: %s",
                topUpPassenger.getName(),
                formatMoney(topUpPassenger.getWalletBalance())));
        passengerTierBadge.setText(topUpPassenger.getRole());

        baseFareValue.setText(formatMoney(topUpAmount));
        seatMultiplierValue.setText("Wallet Credit");
        discountRowLabel.setText("Processing Fee:");
        discountValue.setText("$0.00");
        feeValue.setText("$0.00");
        animateTotalRoll(topUpAmount);

        cardHolderPreview.setText(topUpPassenger.getName().toUpperCase(Locale.ROOT));
        cashRefLabel.setText("Top-Up Reference: " + topUpPassenger.getId());
        cashAmountLabel.setText(formatMoney(topUpAmount));
        updatePayButtonText();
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
        animateWalletCoverageBar(ratio);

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

    private void updateDetectedBrandPill(CardNetwork network) {
        switch (network) {
            case VISA -> {
                detectedBrandPill.setText("Detected: VISA");
                detectedBrandPill.setStyle(
                        "-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF; "
                                + "-fx-background-color: #1D4ED8; -fx-background-radius: 6; -fx-padding: 2 8 2 8;");
            }
            case MASTERCARD -> {
                detectedBrandPill.setText("Detected: MASTERCARD");
                detectedBrandPill.setStyle(
                        "-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #FEF3C7; "
                                + "-fx-background-color: #B91C1C; -fx-background-radius: 6; -fx-padding: 2 8 2 8;");
            }
            case AMEX -> {
                detectedBrandPill.setText("Detected: AMEX");
                detectedBrandPill.setStyle(
                        "-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF; "
                                + "-fx-background-color: #0F766E; -fx-background-radius: 6; -fx-padding: 2 8 2 8;");
            }
            case DISCOVER -> {
                detectedBrandPill.setText("Detected: DISCOVER");
                detectedBrandPill.setStyle(
                        "-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF; "
                                + "-fx-background-color: #C2410C; -fx-background-radius: 6; -fx-padding: 2 8 2 8;");
            }
            default -> {
                detectedBrandPill.setText("Auto-detecting card...");
                detectedBrandPill.setStyle(
                        "-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #475569; "
                                + "-fx-background-color: #EFE8D6; -fx-background-radius: 6; -fx-padding: 2 8 2 8;");
            }
        }
    }

    // highlights whichever card brand matches the typed digits and softly dims the rest
    private void updateMiniNetworkStrip(CardNetwork active) {
        boolean anyDetected = active != CardNetwork.UNKNOWN;
        styleMiniIcon(miniVisaIcon, !anyDetected || active == CardNetwork.VISA, active == CardNetwork.VISA);
        styleMiniIcon(miniMcIcon, !anyDetected || active == CardNetwork.MASTERCARD, active == CardNetwork.MASTERCARD);
        styleMiniIcon(miniAmexIcon, !anyDetected || active == CardNetwork.AMEX, active == CardNetwork.AMEX);
        styleMiniIcon(miniDiscoverIcon, !anyDetected || active == CardNetwork.DISCOVER, active == CardNetwork.DISCOVER);
    }

    private static void styleMiniIcon(StackPane icon, boolean bright, boolean pop) {
        icon.setOpacity(bright ? 1.0 : 0.28);
        ScaleTransition st = new ScaleTransition(Duration.millis(140.0), icon);
        st.setToX(pop ? 1.12 : 1.0);
        st.setToY(pop ? 1.12 : 1.0);
        st.play();
    }

    // swaps the full card theme, watermark artwork, and vector logo whenever the detected network changes
    private void applyCardNetworkVisuals(CardNetwork network, boolean goldenOverride, boolean animate) {
        String faceStyle = goldenOverride ? BLACK_GOLD_CARD_STYLE : switch (network) {
            case VISA -> VISA_CARD_STYLE;
            case MASTERCARD -> MASTERCARD_CARD_STYLE;
            case AMEX -> AMEX_CARD_STYLE;
            case DISCOVER -> DISCOVER_CARD_STYLE;
            default -> NAVY_CARD_FACE_STYLE;
        };
        cardFrontFace.setStyle(faceStyle);
        cardBackFace.setStyle(faceStyle);

        if (goldenOverride) {
            cardEditionBadge.setText("★ CAPTAIN'S BLACK CARD");
        } else {
            cardEditionBadge.setText(switch (network) {
                case VISA -> "VISA SKY PREMIER";
                case MASTERCARD -> "MASTERCARD WORLD";
                case AMEX -> "CENTURION FLIGHT";
                case DISCOVER -> "DISCOVER MILES";
                default -> "AIRLINE PAY";
            });
        }

        if (network == displayedCardNetwork && !animate) {
            return;
        }
        boolean networkChanged = network != displayedCardNetwork;
        displayedCardNetwork = network;

        drawCardWatermark(network, goldenOverride);
        renderCardBrandLogo(network, animate && networkChanged);
        if (animate && networkChanged && network != CardNetwork.UNKNOWN) {
            playCardSheen();
        }
    }

    private void drawCardWatermark(CardNetwork network, boolean goldenOverride) {
        cardWatermarkLayer.getChildren().clear();
        Color tint = goldenOverride
                ? Color.rgb(250, 204, 21, 0.09)
                : switch (network) {
                    case VISA -> Color.rgb(147, 197, 253, 0.12);
                    case MASTERCARD -> Color.rgb(251, 146, 60, 0.11);
                    case AMEX -> Color.rgb(203, 213, 225, 0.12);
                    case DISCOVER -> Color.rgb(253, 186, 116, 0.11);
                    default -> Color.rgb(212, 175, 55, 0.08);
                };

        // subtle overlapping aviation arcs/circles that give each card type a distinct bank card backdrop
        Circle bigRing = new Circle(CARD_W - 36.0, CARD_H - 18.0, 74.0, Color.TRANSPARENT);
        bigRing.setStroke(tint);
        bigRing.setStrokeWidth(16.0);

        Circle innerRing = new Circle(CARD_W - 88.0, 22.0, 46.0, tint);
        cardWatermarkLayer.getChildren().addAll(bigRing, innerRing);
    }

    // renders crisp vector logos for visa, mastercard, amex, discover, or default sky card
    private void renderCardBrandLogo(CardNetwork network, boolean animatePop) {
        cardBrandLogoBox.getChildren().clear();

        switch (network) {
            case VISA -> {
                Label visa = new Label("VISA");
                visa.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-font-style: italic; "
                        + "-fx-text-fill: #FFFFFF;");
                Region underline = new Region();
                underline.setPrefSize(40.0, 2.6);
                underline.setMaxSize(40.0, 2.6);
                underline.setStyle("-fx-background-color: #FACC15; -fx-background-radius: 2;");
                VBox stack = new VBox(1.0, visa, underline);
                stack.setAlignment(Pos.CENTER_RIGHT);
                cardBrandLogoBox.getChildren().add(stack);
            }
            case MASTERCARD -> {
                Label mc = new Label("mastercard");
                mc.setStyle("-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-text-fill: #FDE68A;");
                VBox stack = new VBox(1.0, buildMastercardCircles(8.5), mc);
                stack.setAlignment(Pos.CENTER_RIGHT);
                cardBrandLogoBox.getChildren().add(stack);
            }
            case AMEX -> {
                Label amex = new Label("AMEX");
                amex.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #F8FAFC; "
                        + "-fx-border-color: #E2E8F0; -fx-border-width: 1.4; -fx-border-radius: 4; "
                        + "-fx-padding: 2 7 2 7;");
                cardBrandLogoBox.getChildren().add(amex);
            }
            case DISCOVER -> {
                Circle sun = new Circle(5.0, Color.web("#FB923C"));
                Label disc = new Label("DISCOVER");
                disc.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");
                HBox row = new HBox(4.0, disc, sun);
                row.setAlignment(Pos.CENTER_RIGHT);
                cardBrandLogoBox.getChildren().add(row);
            }
            default -> {
                Label generic = new Label("SKY CARD");
                generic.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #F8FAFC;");
                cardBrandLogoBox.getChildren().add(generic);
            }
        }

        if (animatePop) {
            ScaleTransition pop = new ScaleTransition(Duration.millis(180.0), cardBrandLogoBox);
            pop.setFromX(0.72);
            pop.setFromY(0.72);
            pop.setToX(1.0);
            pop.setToY(1.0);
            pop.setInterpolator(Interpolator.EASE_OUT);
            pop.play();
        }
    }

    private static StackPane buildMiniNetworkIcon(CardNetwork network) {
        StackPane pill = new StackPane();
        pill.setPadding(new Insets(3.0, 7.0, 3.0, 7.0));
        switch (network) {
            case VISA -> {
                pill.setStyle("-fx-background-color: #1D4ED8; -fx-background-radius: 5;");
                Label l = new Label("VISA");
                l.setStyle("-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-font-style: italic; -fx-text-fill: #FFFFFF;");
                pill.getChildren().add(l);
            }
            case MASTERCARD -> {
                pill.setStyle("-fx-background-color: #1F1917; -fx-background-radius: 5;");
                HBox box = new HBox(3.0, buildMastercardCircles(4.5), new Label("MC"));
                box.setAlignment(Pos.CENTER);
                ((Label) box.getChildren().get(1)).setStyle(
                        "-fx-font-size: 9px; -fx-font-weight: bold; -fx-text-fill: #FDE68A;");
                pill.getChildren().add(box);
            }
            case AMEX -> {
                pill.setStyle("-fx-background-color: #0F766E; -fx-background-radius: 5;");
                Label l = new Label("AMEX");
                l.setStyle("-fx-font-size: 9px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");
                pill.getChildren().add(l);
            }
            default -> {
                pill.setStyle("-fx-background-color: #C2410C; -fx-background-radius: 5;");
                Label l = new Label("DISC");
                l.setStyle("-fx-font-size: 9px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");
                pill.getChildren().add(l);
            }
        }
        return pill;
    }

    private static Pane buildMastercardCircles(double radius) {
        double overlap = radius * 1.15;
        Circle red = new Circle(radius, radius, radius, Color.web("#EB001B"));
        Circle orange = new Circle(radius + overlap, radius, radius, Color.rgb(247, 158, 27, 0.88));
        Pane logo = new Pane(red, orange);
        double w = radius * 2.0 + overlap;
        double h = radius * 2.0;
        logo.setMinSize(w, h);
        logo.setPrefSize(w, h);
        logo.setMaxSize(w, h);
        return logo;
    }

    private void updateLiveCardPreview() {
        String raw = cardNumberField.getText();
        cardNumberPreview.setText(formatCardPreview(raw));

        CardNetwork detected = CardNetwork.detect(raw);
        boolean golden = isGoldenTestCard(raw);

        updateDetectedBrandPill(detected);
        updateMiniNetworkStrip(detected);
        applyCardNetworkVisuals(detected, golden, true);

        if (golden && !goldenSkinActive) {
            goldenSkinActive = true;
            playCardSheen();
            spawnGoldSparkles(14);
            showGoldBanner("★ Captain's Black Card unlocked! (Valid Luhn " + detected.getDisplayName() + " demo card)");
        } else if (!golden && goldenSkinActive) {
            goldenSkinActive = false;
        }
    }

    private void updatePayButtonText() {
        if (isTopUpMode()) {
            String verb = METHOD_CASH.equals(selectedMethod) ? "Confirm Cash Top-Up" : "Pay with Card";
            payButton.setText(verb + "  \u00B7  " + formatMoney(topUpAmount));
            return;
        }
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
        mainCard.setTranslateY(20.0);

        FadeTransition fade = new FadeTransition(Duration.millis(260.0), mainCard);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);

        TranslateTransition slide = new TranslateTransition(Duration.millis(260.0), mainCard);
        slide.setFromY(20.0);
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
        if (activeTotalRoll != null) {
            activeTotalRoll.stop();
        }
        DoubleProperty animated = new SimpleDoubleProperty(0.0);
        animated.addListener((obs, o, n) -> totalValue.setText(formatMoney(n.doubleValue())));
        activeTotalRoll = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(animated, 0.0)),
                new KeyFrame(Duration.millis(360.0), new KeyValue(animated, targetTotal, Interpolator.EASE_OUT)));
        activeTotalRoll.play();
    }

    private void animateWalletCoverageBar(double targetRatio) {
        if (activeWalletBarAnim != null) {
            activeWalletBarAnim.stop();
        }
        double start = Math.max(0.0, walletCoverageBar.getProgress());
        activeWalletBarAnim = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(walletCoverageBar.progressProperty(), start)),
                new KeyFrame(Duration.millis(340.0),
                        new KeyValue(walletCoverageBar.progressProperty(), targetRatio, Interpolator.EASE_OUT)));
        activeWalletBarAnim.play();
    }

    private void animateWalletBalanceRoll(double fromBalance, double toBalance) {
        DoubleProperty animated = new SimpleDoubleProperty(fromBalance);
        animated.addListener((obs, o, n) -> walletCurrentLabel.setText(formatMoney(n.doubleValue())));
        Timeline roll = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(animated, fromBalance)),
                new KeyFrame(Duration.millis(480.0), new KeyValue(animated, toBalance, Interpolator.EASE_OUT)));
        roll.play();
    }

    private void spinVaultDial(double angle, double durationMs) {
        RotateTransition spin = new RotateTransition(Duration.millis(durationMs), vaultDial);
        spin.setByAngle(angle);
        spin.setInterpolator(Interpolator.EASE_BOTH);
        spin.play();
    }

    private void playVaultJamShake() {
        RotateTransition r1 = new RotateTransition(Duration.millis(55.0), vaultDial);
        r1.setByAngle(-24.0);
        RotateTransition r2 = new RotateTransition(Duration.millis(55.0), vaultDial);
        r2.setByAngle(48.0);
        RotateTransition r3 = new RotateTransition(Duration.millis(55.0), vaultDial);
        r3.setByAngle(-24.0);
        new SequentialTransition(r1, r2, r3).play();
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
                spawnGoldSparkles(12);
            }
        });
        flip.play();
    }

    private void playCardTapRipple() {
        ScaleTransition tapDown = new ScaleTransition(Duration.millis(110.0), creditCardVisual);
        tapDown.setToX(0.95);
        tapDown.setToY(0.95);
        ScaleTransition tapUp = new ScaleTransition(Duration.millis(140.0), creditCardVisual);
        tapUp.setToX(1.0);
        tapUp.setToY(1.0);
        new SequentialTransition(tapDown, tapUp).play();
        playCardSheen();

        double[] origin = nodeCenterInEffects(creditCardVisual);
        Circle ripple = new Circle(origin[0], origin[1], 18.0, Color.TRANSPARENT);
        ripple.setStroke(Color.web("#FACC15"));
        ripple.setStrokeWidth(3.0);
        effectsLayer.getChildren().add(ripple);

        ScaleTransition grow = new ScaleTransition(Duration.millis(480.0), ripple);
        grow.setFromX(1.0);
        grow.setFromY(1.0);
        grow.setToX(7.5);
        grow.setToY(7.5);
        grow.setInterpolator(Interpolator.EASE_OUT);

        FadeTransition fade = new FadeTransition(Duration.millis(480.0), ripple);
        fade.setFromValue(0.85);
        fade.setToValue(0.0);

        ParallelTransition pt = new ParallelTransition(grow, fade);
        pt.setOnFinished(e -> effectsLayer.getChildren().remove(ripple));
        pt.play();
    }

    // mario style ? block hit: bumps the block, pops a spinning coin, and triggers coin rush on 5 hits
    private void handleMysteryBlockHit() {
        TranslateTransition bumpUp = new TranslateTransition(Duration.millis(85.0), mysteryCoinBlock);
        bumpUp.setToY(-9.0);
        bumpUp.setInterpolator(Interpolator.EASE_OUT);
        TranslateTransition bumpDown = new TranslateTransition(Duration.millis(110.0), mysteryCoinBlock);
        bumpDown.setToY(0.0);
        bumpDown.setInterpolator(Interpolator.EASE_IN);
        new SequentialTransition(bumpUp, bumpDown).play();

        mysteryBlockHits++;
        if (mysteryBlockHits >= 5) {
            mysteryBlockHits = 0;
            launchMarioCoinFountain(mysteryCoinBlock, 12);
            showGoldBanner("★ COIN RUSH! 1-UP FOR THE FLIGHT CREW! ★");
        } else {
            popSingleMarioCoin(mysteryCoinBlock, "+1 COIN");
        }
    }

    // pops one spinning mario style gold coin straight up out of the clicked node with floating text
    private void popSingleMarioCoin(Node anchor, String popupText) {
        double[] center = nodeCenterInEffects(anchor);
        StackPane coin = buildGoldCoin(13.0);
        coin.setLayoutX(center[0] - 13.0);
        coin.setLayoutY(center[1] - 13.0);

        Label popLabel = new Label(popupText);
        popLabel.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 11px; "
                + "-fx-font-weight: bold; -fx-text-fill: #FACC15;");
        popLabel.setLayoutX(center[0] - 20.0);
        popLabel.setLayoutY(center[1] - 32.0);
        effectsLayer.getChildren().addAll(coin, popLabel);

        // rapid 3d flip while shooting upward
        Timeline spin = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(coin.scaleXProperty(), 1.0)),
                new KeyFrame(Duration.millis(95.0), new KeyValue(coin.scaleXProperty(), 0.1)),
                new KeyFrame(Duration.millis(190.0), new KeyValue(coin.scaleXProperty(), 1.0)));
        spin.setCycleCount(3);

        TranslateTransition rise = new TranslateTransition(Duration.millis(310.0), coin);
        rise.setFromY(0.0);
        rise.setToY(-72.0);
        rise.setInterpolator(Interpolator.EASE_OUT);

        TranslateTransition drop = new TranslateTransition(Duration.millis(240.0), coin);
        drop.setFromY(-72.0);
        drop.setToY(-22.0);
        drop.setInterpolator(Interpolator.EASE_IN);

        FadeTransition coinFade = new FadeTransition(Duration.millis(220.0), coin);
        coinFade.setDelay(Duration.millis(330.0));
        coinFade.setToValue(0.0);

        TranslateTransition textFloat = new TranslateTransition(Duration.millis(560.0), popLabel);
        textFloat.setByY(-48.0);
        FadeTransition textFade = new FadeTransition(Duration.millis(560.0), popLabel);
        textFade.setFromValue(1.0);
        textFade.setToValue(0.0);

        ParallelTransition all = new ParallelTransition(
                spin,
                new SequentialTransition(rise, drop),
                coinFade,
                textFloat,
                textFade);
        all.setOnFinished(e -> effectsLayer.getChildren().removeAll(coin, popLabel));
        all.play();
    }

    // shoots a fountain of spinning mario coins out across the screen on cash payment or coin rush
    private void launchMarioCoinFountain(Node anchor, int count) {
        double[] center = nodeCenterInEffects(anchor);
        Random rng = new Random();

        for (int i = 0; i < count; i++) {
            StackPane coin = buildGoldCoin(12.0 + rng.nextInt(5));
            coin.setLayoutX(center[0] - 14.0);
            coin.setLayoutY(center[1] - 14.0);
            effectsLayer.getChildren().add(coin);

            double dx = (rng.nextDouble() - 0.5) * 260.0;
            double peakY = -95.0 - rng.nextDouble() * 115.0;
            double endY = 80.0 + rng.nextDouble() * 90.0;

            Timeline spin = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(coin.scaleXProperty(), 1.0)),
                    new KeyFrame(Duration.millis(85.0), new KeyValue(coin.scaleXProperty(), 0.12)),
                    new KeyFrame(Duration.millis(170.0), new KeyValue(coin.scaleXProperty(), 1.0)));
            spin.setCycleCount(6);

            TranslateTransition moveX = new TranslateTransition(Duration.millis(950.0), coin);
            moveX.setToX(dx);
            moveX.setInterpolator(Interpolator.LINEAR);

            TranslateTransition rise = new TranslateTransition(Duration.millis(430.0), coin);
            rise.setFromY(0.0);
            rise.setToY(peakY);
            rise.setInterpolator(Interpolator.EASE_OUT);

            TranslateTransition fall = new TranslateTransition(Duration.millis(520.0), coin);
            fall.setFromY(peakY);
            fall.setToY(endY);
            fall.setInterpolator(Interpolator.EASE_IN);

            FadeTransition fade = new FadeTransition(Duration.millis(280.0), coin);
            fade.setDelay(Duration.millis(680.0));
            fade.setToValue(0.0);

            ParallelTransition pt = new ParallelTransition(
                    spin, moveX, new SequentialTransition(rise, fall), fade);
            pt.setDelay(Duration.millis(i * 42.0));
            pt.setOnFinished(e -> effectsLayer.getChildren().remove(coin));
            pt.play();
        }
    }

    // streams glowing gold chips from wallet vault across to the pay button during wallet settlement
    private void launchWalletTransferStream() {
        double[] from = nodeCenterInEffects(walletPreviewCard);
        double[] to = nodeCenterInEffects(payButton);

        for (int i = 0; i < 6; i++) {
            StackPane coin = buildGoldCoin(10.0);
            coin.setLayoutX(from[0] - 10.0);
            coin.setLayoutY(from[1] - 10.0);
            effectsLayer.getChildren().add(coin);

            TranslateTransition zip = new TranslateTransition(Duration.millis(420.0), coin);
            zip.setToX(to[0] - from[0]);
            zip.setToY(to[1] - from[1]);
            zip.setInterpolator(Interpolator.EASE_IN);

            Timeline spin = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(coin.scaleXProperty(), 1.0)),
                    new KeyFrame(Duration.millis(75.0), new KeyValue(coin.scaleXProperty(), 0.15)),
                    new KeyFrame(Duration.millis(150.0), new KeyValue(coin.scaleXProperty(), 1.0)));
            spin.setCycleCount(3);

            FadeTransition fade = new FadeTransition(Duration.millis(140.0), coin);
            fade.setDelay(Duration.millis(300.0));
            fade.setToValue(0.0);

            ParallelTransition pt = new ParallelTransition(zip, spin, fade);
            pt.setDelay(Duration.millis(i * 55.0));
            pt.setOnFinished(e -> effectsLayer.getChildren().remove(coin));
            pt.play();
        }
    }

    // plays method-specific flair (card tap / wallet stream / mario coin fountain) then launches full-screen plane airshow
    private void playMethodCelebrationAndVictoryFlight(Invoice invoice) {
        busyAnimating = true;
        payButton.setDisable(true);
        flyStagePlaneTo(CheckoutStage.CLEARED, true);

        if (METHOD_CASH.equals(selectedMethod)) {
            launchMarioCoinFountain(cashPreviewCard, 10);
        } else if (METHOD_WALLET.equals(selectedMethod)) {
            spinVaultDial(540.0, 620.0);
            launchWalletTransferStream();
        } else {
            playCardTapRipple();
        }

        // fly the golden plane all over the screen in an aerobatic loop with smoke contrail
        launchVictoryAirshow(() -> {
            busyAnimating = false;
            payButton.setDisable(false);
            showSuccess("Payment " + invoice.getPayment().getPaymentId()
                    + " completed (" + formatMoney(invoice.getTotalAmount()) + ").");
            spawnGoldSparkles(22);
            openInvoiceOverlay(invoice);
        });
    }

    // sends a golden airplane swooping in a figure-8 loop all over the screen leaving fading contrail puffs
    private void launchVictoryAirshow(Runnable onMainPassDone) {
        double w = Math.max(760.0, getWidth());
        double h = Math.max(440.0, getHeight());

        Label jet = new Label("✈");
        jet.setStyle("-fx-font-size: 30px; -fx-text-fill: #FACC15;");
        jet.setEffect(new DropShadow(12.0, Color.web("#D4AF37")));
        effectsLayer.getChildren().add(jet);

        Path flightPath = new Path(
                new MoveTo(-40.0, h * 0.78),
                new CubicCurveTo(w * 0.25, h * 0.72, w * 0.42, h * 0.14, w * 0.72, h * 0.24),
                new CubicCurveTo(w * 0.94, h * 0.32, w * 0.88, h * 0.76, w * 0.56, h * 0.68),
                new CubicCurveTo(w * 0.24, h * 0.60, w * 0.12, h * 0.16, w * 0.46, h * 0.15),
                new CubicCurveTo(w * 0.72, h * 0.14, w * 0.88, h * 0.36, w + 70.0, h * 0.12));

        PathTransition airshow = new PathTransition(Duration.millis(1750.0), flightPath, jet);
        airshow.setOrientation(PathTransition.OrientationType.ORTHOGONAL_TO_TANGENT);
        airshow.setInterpolator(Interpolator.EASE_BOTH);

        // drop small glowing contrail dots behind the plane every 38ms so you can see the whole flight loop
        Timeline trailSpawner = new Timeline(new KeyFrame(Duration.millis(38.0), e -> {
            double cx = jet.getTranslateX() + jet.getBoundsInLocal().getWidth() / 2.0;
            double cy = jet.getTranslateY() + jet.getBoundsInLocal().getHeight() / 2.0;
            if (cx < 0 || cx > w || cy < 0 || cy > h) {
                return;
            }
            Circle puff = new Circle(cx, cy, 3.2, Color.rgb(250, 204, 21, 0.78));
            effectsLayer.getChildren().add(0, puff);

            FadeTransition puffFade = new FadeTransition(Duration.millis(620.0), puff);
            puffFade.setFromValue(0.78);
            puffFade.setToValue(0.0);
            ScaleTransition puffGrow = new ScaleTransition(Duration.millis(620.0), puff);
            puffGrow.setToX(2.4);
            puffGrow.setToY(2.4);
            ParallelTransition pt = new ParallelTransition(puffFade, puffGrow);
            pt.setOnFinished(ev -> effectsLayer.getChildren().remove(puff));
            pt.play();
        }));
        trailSpawner.setCycleCount(Animation.INDEFINITE);

        // open invoice right as the plane finishes its main celebratory sweep
        PauseTransition openTrigger = new PauseTransition(Duration.millis(1200.0));
        openTrigger.setOnFinished(e -> {
            if (onMainPassDone != null) {
                onMainPassDone.run();
            }
        });

        airshow.setOnFinished(e -> {
            trailSpawner.stop();
            effectsLayer.getChildren().remove(jet);
        });

        trailSpawner.play();
        airshow.play();
        openTrigger.play();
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

    private void openInvoiceOverlay(Invoice invoice) {
        Booking b = invoice.getBooking();
        Flight f = b.getFlight();
        Seat s = b.getSeat();
        Passenger p = b.getPassenger();
        Payment pay = invoice.getPayment();

        invoiceSubtitle.setText(String.format(
                Locale.ROOT,
                "Ref %s  \u00B7  Issued %s",
                pay.getPaymentId(),
                invoice.getIssuedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH))));
        invoiceReceiptArea.setText(invoice.formatReceipt());
        populateInvoiceReceiptCard(invoice, b, f, s, p, pay);
        drawBarcode(invoiceBarcodePane,
                pay.getPaymentId() + b.getBookingId(),
                340.0, 34.0);

        invoiceModalOpen = true;
        invoiceModalHost.setVisible(true);

        modalBackdrop.setOpacity(0.0);
        invoicePrinterShell.setOpacity(0.0);
        invoicePrinterShell.setScaleX(0.95);
        invoicePrinterShell.setScaleY(0.95);

        // Start receipt tucked inside the printer slot above the clip boundary
        invoiceModalCard.setOpacity(1.0);
        invoiceModalCard.setScaleX(1.0);
        invoiceModalCard.setScaleY(1.0);
        invoiceModalCard.setTranslateY(-520.0);
        printerLed.setFill(Color.web("#F59E0B"));
        printerStatusLbl.setText("PRINTING RECEIPT\u2026");
        printerStatusLbl.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 10px; "
                + "-fx-font-weight: bold; -fx-text-fill: #FDE68A;");

        paidStamp.setOpacity(0.0);
        paidStamp.setScaleX(1.9);
        paidStamp.setScaleY(1.9);

        FadeTransition bgIn = new FadeTransition(Duration.millis(200.0), modalBackdrop);
        bgIn.setToValue(BACKDROP_OPACITY);

        FadeTransition shellIn = new FadeTransition(Duration.millis(200.0), invoicePrinterShell);
        shellIn.setToValue(1.0);
        ScaleTransition shellPop = new ScaleTransition(Duration.millis(200.0), invoicePrinterShell);
        shellPop.setToX(1.0);
        shellPop.setToY(1.0);
        shellPop.setInterpolator(Interpolator.EASE_OUT);

        // Stepped thermal-printer paper feed out of the slot (feels like a real receipt printer!)
        Timeline paperFeed = new Timeline(
                new KeyFrame(Duration.millis(0), new KeyValue(invoiceModalCard.translateYProperty(), -520.0)),
                new KeyFrame(Duration.millis(180), new KeyValue(invoiceModalCard.translateYProperty(), -385.0, Interpolator.EASE_OUT)),
                new KeyFrame(Duration.millis(230), new KeyValue(invoiceModalCard.translateYProperty(), -385.0)),
                new KeyFrame(Duration.millis(430), new KeyValue(invoiceModalCard.translateYProperty(), -220.0, Interpolator.EASE_OUT)),
                new KeyFrame(Duration.millis(485), new KeyValue(invoiceModalCard.translateYProperty(), -220.0)),
                new KeyFrame(Duration.millis(700), new KeyValue(invoiceModalCard.translateYProperty(), -65.0, Interpolator.EASE_OUT)),
                new KeyFrame(Duration.millis(750), new KeyValue(invoiceModalCard.translateYProperty(), -65.0)),
                new KeyFrame(Duration.millis(920), new KeyValue(invoiceModalCard.translateYProperty(), 0.0, Interpolator.EASE_OUT))
        );
        paperFeed.setOnFinished(e -> {
            printerLed.setFill(Color.web("#22C55E"));
            printerStatusLbl.setText("RECEIPT READY");
            printerStatusLbl.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 10px; "
                    + "-fx-font-weight: bold; -fx-text-fill: #86EFAC;");
        });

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
                new ParallelTransition(bgIn, shellIn, shellPop),
                paperFeed,
                new ParallelTransition(shimmer, stampSlam, stampFade));
        seq.play();
    }

    private void populateInvoiceReceiptCard(
            Invoice invoice, Booking b, Flight f, Seat s, Passenger p, Payment pay) {
        invoiceReceiptBox.getChildren().clear();

        // Hero route strip (ORIGIN --- ✈ --- DEST)
        Label origLbl = new Label(f.getOrigin());
        origLbl.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        Label destLbl = new Label(f.getDestination());
        destLbl.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");

        Region dashL = new Region();
        dashL.setPrefHeight(1.5);
        dashL.setStyle("-fx-border-color: #D4AF37; -fx-border-width: 0 0 1.5 0; -fx-border-style: dashed;");
        HBox.setHgrow(dashL, Priority.ALWAYS);

        Label planeGlyph = new Label("  \u2708  ");
        planeGlyph.setStyle("-fx-font-size: 14px; -fx-text-fill: #B8922E;");

        Region dashR = new Region();
        dashR.setPrefHeight(1.5);
        dashR.setStyle("-fx-border-color: #D4AF37; -fx-border-width: 0 0 1.5 0; -fx-border-style: dashed;");
        HBox.setHgrow(dashR, Priority.ALWAYS);

        HBox routeHero = new HBox(8.0, origLbl, dashL, planeGlyph, dashR, destLbl);
        routeHero.setAlignment(Pos.CENTER);

        Label flightSub = new Label(String.format(
                Locale.ROOT, "%s (%s)  \u00B7  Seat %s (%s)",
                f.getFlightId(), f.getAirline().getName(), s.getSeatNumber(), s.getSeatClass()));
        flightSub.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #475569;");
        VBox heroBox = new VBox(2.0, routeHero, flightSub);
        heroBox.setAlignment(Pos.CENTER);

        // Cream metadata grid
        String methodText = pay instanceof CreditCardPayment cc
                ? cc.getCardNetwork().name() + " " + cc.getMaskedCardNumber()
                : pay.getPaymentType();

        HBox metaRow1 = new HBox(12.0,
                invoiceMetaCell("PASSENGER", p.getName() + " (" + p.getRole() + ")"),
                invoiceMetaCell("BOOKING ID", b.getBookingId()));
        HBox metaRow2 = new HBox(12.0,
                invoiceMetaCell("PAYMENT METHOD", methodText),
                invoiceMetaCell("STATUS", pay.getStatus().name()));
        VBox metaCard = new VBox(8.0, metaRow1, metaRow2);
        metaCard.setStyle("-fx-background-color: #F7F1E2; -fx-background-radius: 8; "
                + "-fx-border-color: #E2D9C2; -fx-border-radius: 8; -fx-padding: 10 12 10 12;");

        // Perforated gold divider
        Region divider = new Region();
        divider.setPrefHeight(2.0);
        divider.setStyle("-fx-border-color: #D4AF37; -fx-border-width: 0 0 1.2 0; -fx-border-style: dashed;");

        // Fare breakdown rows
        VBox fareRows = new VBox(5.0,
                invoiceFareRow("Base Flight Fare", formatMoney(invoice.getBaseFlightPrice()), "#334155"),
                invoiceFareRow(
                        String.format(Locale.ROOT, "Seat Class (\u00D7%.2f)", invoice.getSeatMultiplier()),
                        formatMoney(invoice.getSubtotalBeforeDiscount()), "#334155"),
                invoiceFareRow(
                        String.format(Locale.ROOT, "Tier Discount (%.0f%%)", invoice.getDiscountRate() * 100.0),
                        "-" + formatMoney(invoice.getDiscountAmount()),
                        invoice.getDiscountAmount() > 0 ? "#166534" : "#64748B"),
                invoiceFareRow("Airport & Service Fee", formatMoney(invoice.getServiceFee()), "#334155"));

        Region totalRule = new Region();
        totalRule.setPrefHeight(1.0);
        totalRule.setStyle("-fx-background-color: #E2D9C2;");

        Label totalKey = new Label("TOTAL PAID");
        totalKey.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        Label totalVal = new Label(formatMoney(invoice.getTotalAmount()));
        totalVal.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 18px; "
                + "-fx-font-weight: bold; -fx-text-fill: #0F2347;");
        Region tSpacer = new Region();
        HBox.setHgrow(tSpacer, Priority.ALWAYS);
        HBox totalRow = new HBox(8.0, totalKey, tSpacer, totalVal);
        totalRow.setAlignment(Pos.CENTER_LEFT);
        totalRow.setPadding(new Insets(2.0, 0.0, 0.0, 0.0));

        invoiceReceiptBox.getChildren().addAll(heroBox, metaCard, divider, fareRows, totalRule, totalRow);
    }

    private static VBox invoiceMetaCell(String label, String value) {
        Label k = new Label(label);
        k.setStyle("-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        Label v = new Label(value);
        v.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        VBox box = new VBox(2.0, k, v);
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    private static HBox invoiceFareRow(String label, String amount, String valColor) {
        Label k = new Label(label);
        k.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569;");
        Label v = new Label(amount);
        v.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 12px; "
                + "-fx-font-weight: bold; -fx-text-fill: " + valColor + ";");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox row = new HBox(8.0, k, sp, v);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void closeInvoiceOverlay() {
        if (!invoiceModalOpen) {
            return;
        }
        FadeTransition bgOut = new FadeTransition(Duration.millis(170.0), modalBackdrop);
        bgOut.setToValue(0.0);
        FadeTransition shellOut = new FadeTransition(Duration.millis(170.0), invoicePrinterShell);
        shellOut.setToValue(0.0);
        TranslateTransition cardDown = new TranslateTransition(Duration.millis(170.0), invoiceModalCard);
        cardDown.setToY(32.0);

        ParallelTransition close = new ParallelTransition(bgOut, shellOut, cardDown);
        close.setOnFinished(e -> {
            invoiceModalHost.setVisible(false);
            invoiceModalOpen = false;
            if (onInvoiceClosed != null) {
                onInvoiceClosed.run();
            }
        });
        close.play();
    }

    // easter egg 2: clicking the header plane 3 times launches the full-screen victory airshow on demand
    private void handlePlaneEasterEggClick() {
        RotateTransition spin = new RotateTransition(Duration.millis(260.0), planeEmblem);
        spin.setByAngle(360.0);
        spin.play();

        planeClickCount++;
        if (planeClickCount >= 3) {
            planeClickCount = 0;
            launchVictoryAirshow(null);
            showGoldBanner("✈ Captain's Airshow! Cleared for smooth checkout!");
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

    // easter egg 5: ctrl+shift+t cycles through valid Luhn demo cards for visa, mastercard, amex, and discover
    private void triggerDemoCardShortcut() {
        selectMethod(METHOD_CARD);
        String[] demoCards = {
                "4242-4242-4242-4242",
                "5555-5555-5555-4444",
                "3782-822463-10005",
                "6011-1111-1111-1117"
        };
        String validExpiry = YearMonth.now().plusYears(2).format(DateTimeFormatter.ofPattern("MM/yy"));
        cardNumberField.setText(demoCards[demoCycleIndex % demoCards.length]);
        cardExpiryField.setText(validExpiry);
        demoCycleIndex = (demoCycleIndex + 1) % demoCards.length;
    }

    private void spawnGoldSparkles(int count) {
        double centerX = Math.max(380.0, getWidth() / 2.0);
        double centerY = Math.max(200.0, getHeight() / 2.0);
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

    // maps any button or card center into effectsLayer coordinates so coins and ripples spawn right on target
    private double[] nodeCenterInEffects(Node node) {
        if (node != null && node.getScene() != null && effectsLayer.getScene() != null) {
            Bounds inScene = node.localToScene(node.getBoundsInLocal());
            Bounds inFx = effectsLayer.sceneToLocal(inScene);
            if (inFx != null) {
                return new double[] {
                        inFx.getMinX() + inFx.getWidth() / 2.0,
                        inFx.getMinY() + inFx.getHeight() / 2.0
                };
            }
        }
        return new double[] {
                Math.max(260.0, getWidth() * 0.35),
                Math.max(180.0, getHeight() * 0.45)
        };
    }

    // navy radar puck with gold ring so the stage airplane pops clearly over the track dots
    private static StackPane buildStagePlaneBadge() {
        Circle puck = new Circle(13.0, Color.web("#0B1626"));
        puck.setStroke(Color.web("#FACC15"));
        puck.setStrokeWidth(1.8);
        puck.setEffect(new DropShadow(8.0, Color.rgb(250, 204, 21, 0.55)));

        Label icon = new Label("✈");
        icon.setStyle("-fx-font-size: 13px; -fx-text-fill: #FACC15;");

        StackPane badge = new StackPane(puck, icon);
        badge.setMinSize(26.0, 26.0);
        badge.setPrefSize(26.0, 26.0);
        badge.setMaxSize(26.0, 26.0);
        return badge;
    }

    private static StackPane buildGoldCoin(double radius) {
        Circle outer = new Circle(radius);
        outer.setFill(new RadialGradient(
                0, 0, 0.35, 0.30, 0.75, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.web("#FEF08A")),
                new Stop(0.55, Color.web("#FACC15")),
                new Stop(1.0, Color.web("#B45309"))));
        outer.setStroke(Color.web("#78350F"));
        outer.setStrokeWidth(1.5);

        Circle inner = new Circle(radius * 0.74, Color.TRANSPARENT);
        inner.setStroke(Color.web("#FEF9C3"));
        inner.setStrokeWidth(1.2);

        Label emblem = new Label("$");
        emblem.setStyle("-fx-font-size: " + Math.max(10, (int) (radius * 0.92))
                + "px; -fx-font-weight: bold; -fx-text-fill: #78350F;");

        StackPane coin = new StackPane(outer, inner, emblem);
        coin.setMinSize(radius * 2.0, radius * 2.0);
        coin.setPrefSize(radius * 2.0, radius * 2.0);
        coin.setMaxSize(radius * 2.0, radius * 2.0);
        return coin;
    }

    private static StackPane buildMysteryBlock() {
        Rectangle box = new Rectangle(34.0, 34.0);
        box.setArcWidth(8.0);
        box.setArcHeight(8.0);
        box.setFill(new LinearGradient(
                0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.web("#FDE047")),
                new Stop(1.0, Color.web("#CA8A04"))));
        box.setStroke(Color.web("#78350F"));
        box.setStrokeWidth(1.8);

        Label q = new Label("?");
        q.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 19px; "
                + "-fx-font-weight: bold; -fx-text-fill: #FFFFFF;");
        q.setEffect(new DropShadow(2.0, 1.0, 1.0, Color.web("#78350F")));

        StackPane block = new StackPane(box, q);
        block.setMinSize(34.0, 34.0);
        block.setPrefSize(34.0, 34.0);
        block.setMaxSize(34.0, 34.0);
        return block;
    }

    private static Group buildVaultDial() {
        Circle outer = new Circle(0.0, 0.0, 19.0, Color.web("#0B1626"));
        outer.setStroke(Color.web("#D4AF37"));
        outer.setStrokeWidth(2.2);

        Circle inner = new Circle(0.0, 0.0, 7.0, Color.web("#D4AF37"));

        Line hSpoke = new Line(-16.0, 0.0, 16.0, 0.0);
        hSpoke.setStroke(Color.web("#E6C766"));
        hSpoke.setStrokeWidth(2.0);

        Line vSpoke = new Line(0.0, -16.0, 0.0, 16.0);
        vSpoke.setStroke(Color.web("#E6C766"));
        vSpoke.setStrokeWidth(2.0);

        Circle dot = new Circle(0.0, 0.0, 3.0, Color.web("#0F2347"));
        return new Group(outer, hSpoke, vSpoke, inner, dot);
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
        k.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569;");
        return priceRow(k, valueLabel);
    }

    private static HBox priceRow(Label keyLabel, Label valueLabel) {
        if (keyLabel.getStyle() == null || keyLabel.getStyle().isBlank()) {
            keyLabel.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569;");
        }
        if (valueLabel.getStyle() == null || valueLabel.getStyle().isBlank()) {
            valueLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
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
