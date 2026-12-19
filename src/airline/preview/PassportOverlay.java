package airline.preview;

import airline.users.Discountable;
import airline.users.FrequentFlyer;
import airline.users.Passenger;
import airline.users.VIPPassenger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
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
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Scale;
import javafx.util.Duration;

/**
 * Full-size open passport modal overlay with fixed identity page, spine-hinged page flips,
 * deduplicated travel stamps, and local animation settings.
 */
public class PassportOverlay extends StackPane {

    private static final double PAGE_WIDTH = 360.0;
    private static final double PAGE_HEIGHT = 480.0;
    private static final double BOOKLET_WIDTH = PAGE_WIDTH * 2.0;
    private static final double BOOKLET_HEIGHT = PAGE_HEIGHT;
    private static final double BACKDROP_OPACITY = 0.55;
    private static final double OPEN_SCALE_FROM = 0.15;
    private static final double OPEN_TRANSLATE_Y = 40.0;

    private static final double BACKDROP_FADE_MS = 180.0;
    private static final double COVER_FADE_MS = 120.0;
    private static final double COVER_FLIP_MS = 150.0;
    private static final double BOOKLET_OPEN_MS = 250.0;
    private static final double BOOKLET_CLOSE_MS = 250.0;
    private static final double FLIP_PHASE_OUT_MS = 160.0;
    private static final double FLIP_PHASE_IN_MS = 150.0;
    private static final double STAMP_IN_MS = 180.0;
    private static final double STAMP_STAGGER_MS = 40.0;
    private static final double REDUCED_FADE_MS = 110.0;

    private static final int GRID_COLS = 3;
    private static final int GRID_ROWS = 3;
    private static final int STAMPS_PER_PAGE = GRID_COLS * GRID_ROWS;
    private static final double STAMP_GRID_WIDTH = 324.0;
    private static final double STAMP_GRID_HEIGHT = 330.0;
    private static final double STAMP_WIDTH = 94.0;
    private static final double STAMP_HEIGHT = 60.0;
    private static final double STAMP_JITTER_FRACTION = 0.10;
    private static final double STAMP_FINAL_OPACITY = 0.85;

    private static final Color SHADOW_DARK = Color.rgb(0, 0, 0, 0.45);
    private static final Color LEAF_SHADOW_START = Color.rgb(15, 23, 42, 0.22);
    private static final Color LEAF_SHADOW_END = Color.rgb(15, 23, 42, 0.0);

    private static final String PAGE_BG_STYLE = "-fx-background-color: #FDF9F0;";
    private static final String HEADER_STYLE =
            "-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0F2347;";
    private static final String SUBHEADER_STYLE =
            "-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #9A7B2C;";
    private static final String KEY_STYLE = "-fx-font-size: 10px; -fx-text-fill: #64748B;";
    private static final String VAL_STYLE = "-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #0F172A;";
    private static final String TAB_INACTIVE_STYLE =
            "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #64748B; "
                    + "-fx-padding: 4 10 4 10; -fx-border-color: transparent; -fx-border-width: 0 0 2 0;";
    private static final String TAB_ACTIVE_STYLE =
            "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0F2347; "
                    + "-fx-padding: 4 10 4 10; -fx-border-color: #D4AF37; -fx-border-width: 0 0 2 0;";

    private final Passenger passenger;
    private final StampSource stampSource;
    private final Rectangle backdrop = new Rectangle();
    private final StackPane passport = new StackPane();
    private final StackPane rightPageContentHost = new StackPane();
    private final Region leftTurningLeaf = new Region();
    private final Scale leftLeafScale = new Scale(0.0, 1.0, PAGE_WIDTH, PAGE_HEIGHT / 2.0);
    private final Rectangle rightFoldShadow = new Rectangle(24.0, PAGE_HEIGHT);

    private final Map<PassportPage, Node> pageNodes = new HashMap<>();
    private final Map<PassportPage, Scale> pageScales = new HashMap<>();
    private final Map<PassportPage, Label> tabLabels = new HashMap<>();

    private final List<Pane> stampSubPages = new ArrayList<>();
    private final List<List<StampView>> stampSubPageViews = new ArrayList<>();
    private final StackPane stampSubPageHost = new StackPane();
    private final Label stampPagerLabel = new Label("1 / 1");
    private final Label stampPrevLabel = new Label("‹ Prev");
    private final Label stampNextLabel = new Label("Next ›");

    private Node coverNode;
    private Label walletValueLabel;
    private Runnable onWalletChanged;
    private java.util.function.Consumer<Double> onRequestAddFunds;
    private PassportPage currentPage = PassportPage.DETAILS;
    private int currentStampSubPage = 0;
    private boolean open = false;
    private boolean animating = false;
    private boolean turning = false;
    private boolean stampsAnimatedOnce = false;
    private boolean reduceMotion = false;
    private double animationSpeed = 1.0;

    private Scene attachedScene;
    private final EventHandler<KeyEvent> escFilter;

    /**
     * Builds a hidden passport overlay for the given passenger (nullable) and stamp source.
     */
    public PassportOverlay(Passenger passenger, StampSource stampSource) {
        this.passenger = passenger;
        this.stampSource = stampSource;

        setVisible(false);
        setOpacity(0.0);
        setPickOnBounds(true);

        backdrop.widthProperty().bind(widthProperty());
        backdrop.heightProperty().bind(heightProperty());
        backdrop.setFill(Color.BLACK);
        backdrop.setOpacity(0.0);
        backdrop.setOnMouseClicked(e -> close());

        buildBooklet();

        getChildren().addAll(backdrop, passport);

        escFilter = event -> {
            if (event.getCode() == KeyCode.ESCAPE && open) {
                close();
                event.consume();
            }
        };
    }

    /**
     * Registers a callback invoked when the passenger requests a wallet top-up,
     * redirecting them to the PaymentPanel instead of crediting directly.
     */
    public void setOnRequestAddFunds(java.util.function.Consumer<Double> onRequestAddFunds) {
        this.onRequestAddFunds = onRequestAddFunds;
    }

    /**
     * Associates the small cover node so opening and closing can animate it in sync.
     */
    public void setCoverNode(Node cover) {
        this.coverNode = cover;
    }

    /**
     * Registers a callback invoked after the passenger deposits funds into their wallet.
     */
    public void setOnWalletChanged(Runnable onWalletChanged) {
        this.onWalletChanged = onWalletChanged;
    }

    /**
     * Refreshes the displayed wallet balance from the current passenger.
     */
    public void refreshWalletBalance() {
        if (passenger != null && walletValueLabel != null) {
            double rounded = Math.round(passenger.getWalletBalance() * 100.0) / 100.0;
            walletValueLabel.setText(String.format(Locale.ROOT, "$%.2f USD", rounded));
        }
    }

    /**
     * Plays the passport opening sequence; ignored if already open or mid-transition.
     */
    public void open() {
        if (open || animating) {
            return;
        }
        animating = true;
        open = true;

        setVisible(true);
        setOpacity(1.0);
        passport.setVisible(true);
        attachEscFilter();

        if (reduceMotion) {
            if (coverNode != null) {
                coverNode.setVisible(false);
            }
            backdrop.setOpacity(BACKDROP_OPACITY);
            passport.setScaleX(1.0);
            passport.setScaleY(1.0);
            passport.setTranslateY(0.0);
            passport.setOpacity(0.0);

            FadeTransition fade = new FadeTransition(Duration.millis(REDUCED_FADE_MS), passport);
            fade.setFromValue(0.0);
            fade.setToValue(1.0);
            fade.setOnFinished(e -> {
                animating = false;
                passport.requestFocus();
                triggerStampsAppearIfNeeded();
            });
            fade.play();
            return;
        }

        backdrop.setOpacity(0.0);
        passport.setOpacity(1.0);
        passport.setScaleX(OPEN_SCALE_FROM);
        passport.setScaleY(OPEN_SCALE_FROM);
        passport.setTranslateY(OPEN_TRANSLATE_Y);

        FadeTransition backdropFade = new FadeTransition(scaledDuration(BACKDROP_FADE_MS), backdrop);
        backdropFade.setFromValue(0.0);
        backdropFade.setToValue(BACKDROP_OPACITY);

        ParallelTransition coverStep = new ParallelTransition();
        if (coverNode != null) {
            Scale coverPivot = new Scale(1.0, 1.0, 0.0, coverNode.getBoundsInLocal().getHeight() / 2.0);
            coverNode.getTransforms().setAll(coverPivot);
            Timeline coverFlip = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(coverPivot.xProperty(), 1.0)),
                    new KeyFrame(scaledDuration(COVER_FLIP_MS),
                            new KeyValue(coverPivot.xProperty(), 0.0, Interpolator.EASE_IN))
            );
            FadeTransition coverFade = new FadeTransition(scaledDuration(COVER_FADE_MS), coverNode);
            coverFade.setFromValue(1.0);
            coverFade.setToValue(0.0);
            coverStep.getChildren().addAll(coverFlip, coverFade);
            coverStep.setOnFinished(e -> coverNode.setVisible(false));
        }

        ScaleTransition scaleIn = new ScaleTransition(scaledDuration(BOOKLET_OPEN_MS), passport);
        scaleIn.setFromX(OPEN_SCALE_FROM);
        scaleIn.setFromY(OPEN_SCALE_FROM);
        scaleIn.setToX(1.0);
        scaleIn.setToY(1.0);
        scaleIn.setInterpolator(Interpolator.EASE_OUT);

        TranslateTransition riseIn = new TranslateTransition(scaledDuration(BOOKLET_OPEN_MS), passport);
        riseIn.setFromY(OPEN_TRANSLATE_Y);
        riseIn.setToY(0.0);
        riseIn.setInterpolator(Interpolator.EASE_OUT);

        ParallelTransition bookletStep = new ParallelTransition(scaleIn, riseIn);

        SequentialTransition sequence = new SequentialTransition(backdropFade, coverStep, bookletStep);
        sequence.setOnFinished(e -> {
            animating = false;
            passport.requestFocus();
            triggerStampsAppearIfNeeded();
        });
        sequence.play();
    }

    /**
     * Plays the passport closing sequence and restores the cover node cleanly.
     */
    public void close() {
        if (!open || animating) {
            return;
        }
        animating = true;
        detachEscFilter();

        if (reduceMotion) {
            FadeTransition fade = new FadeTransition(Duration.millis(REDUCED_FADE_MS), this);
            fade.setFromValue(1.0);
            fade.setToValue(0.0);
            fade.setOnFinished(e -> finishClose());
            fade.play();
            return;
        }

        FadeTransition backdropOut = new FadeTransition(scaledDuration(BOOKLET_CLOSE_MS), backdrop);
        backdropOut.setFromValue(backdrop.getOpacity());
        backdropOut.setToValue(0.0);

        ScaleTransition scaleOut = new ScaleTransition(scaledDuration(BOOKLET_CLOSE_MS), passport);
        scaleOut.setFromX(1.0);
        scaleOut.setFromY(1.0);
        scaleOut.setToX(OPEN_SCALE_FROM);
        scaleOut.setToY(OPEN_SCALE_FROM);
        scaleOut.setInterpolator(Interpolator.EASE_IN);

        TranslateTransition dropOut = new TranslateTransition(scaledDuration(BOOKLET_CLOSE_MS), passport);
        dropOut.setFromY(0.0);
        dropOut.setToY(OPEN_TRANSLATE_Y);
        dropOut.setInterpolator(Interpolator.EASE_IN);

        ParallelTransition closeAnim = new ParallelTransition(backdropOut, scaleOut, dropOut);
        closeAnim.setOnFinished(e -> finishClose());
        closeAnim.play();
    }

    /**
     * Returns {@code true} while the passport overlay is open.
     */
    public boolean isOpen() {
        return open;
    }

    private void finishClose() {
        passport.setVisible(false);
        setVisible(false);
        setOpacity(0.0);
        open = false;

        if (coverNode != null) {
            coverNode.getTransforms().clear();
            coverNode.setScaleX(1.0);
            coverNode.setScaleY(1.0);
            coverNode.setVisible(true);
            if (reduceMotion) {
                coverNode.setOpacity(1.0);
                animating = false;
            } else {
                FadeTransition coverBack = new FadeTransition(scaledDuration(COVER_FADE_MS), coverNode);
                coverBack.setFromValue(0.0);
                coverBack.setToValue(1.0);
                coverBack.setOnFinished(e -> animating = false);
                coverBack.play();
            }
        } else {
            animating = false;
        }
    }

    private void buildBooklet() {
        passport.setMinSize(BOOKLET_WIDTH + 16.0, BOOKLET_HEIGHT + 16.0);
        passport.setPrefSize(BOOKLET_WIDTH + 16.0, BOOKLET_HEIGHT + 16.0);
        passport.setMaxSize(BOOKLET_WIDTH + 16.0, BOOKLET_HEIGHT + 16.0);
        passport.setStyle(
                "-fx-background-color: #0F2347; -fx-background-radius: 12; "
                        + "-fx-border-color: #D4AF37; -fx-border-radius: 12; -fx-border-width: 1.5; "
                        + "-fx-padding: 8;");
        passport.setEffect(new DropShadow(28.0, 0.0, 12.0, SHADOW_DARK));
        passport.setFocusTraversable(true);
        passport.setVisible(false);
        passport.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);

        // Left page (fixed identity page + turning leaf overlay for spine-hinged flips)
        StackPane leftPageHost = new StackPane();
        leftPageHost.setMinSize(PAGE_WIDTH, PAGE_HEIGHT);
        leftPageHost.setPrefSize(PAGE_WIDTH, PAGE_HEIGHT);
        leftPageHost.setMaxSize(PAGE_WIDTH, PAGE_HEIGHT);

        VBox identityPage = buildIdentityPage();

        leftTurningLeaf.setMinSize(PAGE_WIDTH, PAGE_HEIGHT);
        leftTurningLeaf.setPrefSize(PAGE_WIDTH, PAGE_HEIGHT);
        leftTurningLeaf.setMaxSize(PAGE_WIDTH, PAGE_HEIGHT);
        leftTurningLeaf.setStyle(
                "-fx-background-color: linear-gradient(to left, #ECE3CC, #F8F3E6); "
                        + "-fx-border-color: #D6CCB2; -fx-border-width: 0 1 0 1;");
        leftTurningLeaf.getTransforms().add(leftLeafScale);
        leftTurningLeaf.setMouseTransparent(true);
        leftTurningLeaf.setVisible(false);

        leftPageHost.getChildren().addAll(identityPage, leftTurningLeaf);

        // Right page (menu pages + fold shadow + bottom tab strip + close x)
        StackPane rightPageShell = new StackPane();
        rightPageShell.setMinSize(PAGE_WIDTH, PAGE_HEIGHT);
        rightPageShell.setPrefSize(PAGE_WIDTH, PAGE_HEIGHT);
        rightPageShell.setMaxSize(PAGE_WIDTH, PAGE_HEIGHT);
        rightPageShell.setStyle(PAGE_BG_STYLE + "-fx-border-color: #E2D9C2; -fx-border-width: 0 0 0 1;");

        rightPageContentHost.setMinSize(PAGE_WIDTH, PAGE_HEIGHT - 44.0);
        rightPageContentHost.setPrefSize(PAGE_WIDTH, PAGE_HEIGHT - 44.0);
        rightPageContentHost.setMaxSize(PAGE_WIDTH, PAGE_HEIGHT - 44.0);
        StackPane.setAlignment(rightPageContentHost, Pos.TOP_CENTER);

        registerPage(PassportPage.DETAILS, buildDetailsPage());
        registerPage(PassportPage.STAMPS, buildStampsPage());
        registerPage(PassportPage.SETTINGS, buildSettingsPage());

        for (Map.Entry<PassportPage, Node> entry : pageNodes.entrySet()) {
            entry.getValue().setVisible(entry.getKey() == currentPage);
        }

        rightFoldShadow.setFill(new LinearGradient(
                0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, LEAF_SHADOW_START),
                new Stop(1.0, LEAF_SHADOW_END)));
        rightFoldShadow.setMouseTransparent(true);
        rightFoldShadow.setVisible(false);
        StackPane.setAlignment(rightFoldShadow, Pos.CENTER_LEFT);

        HBox tabStrip = buildTabStrip();
        StackPane.setAlignment(tabStrip, Pos.BOTTOM_CENTER);

        Label closeLabel = new Label("✕");
        closeLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #64748B; -fx-padding: 8 12 8 12;");
        closeLabel.setCursor(Cursor.HAND);
        closeLabel.setOnMouseClicked(e -> {
            e.consume();
            close();
        });
        StackPane.setAlignment(closeLabel, Pos.TOP_RIGHT);

        rightPageShell.getChildren().addAll(rightPageContentHost, rightFoldShadow, tabStrip, closeLabel);

        // Centre spine gutter shadow
        Rectangle spineShadow = new Rectangle(18.0, BOOKLET_HEIGHT);
        spineShadow.setFill(new LinearGradient(
                0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.rgb(15, 23, 42, 0.0)),
                new Stop(0.5, Color.rgb(15, 23, 42, 0.16)),
                new Stop(1.0, Color.rgb(15, 23, 42, 0.0))));
        spineShadow.setMouseTransparent(true);

        HBox pages = new HBox(leftPageHost, rightPageShell);
        pages.setAlignment(Pos.CENTER);

        StackPane spread = new StackPane(pages, spineShadow);
        passport.getChildren().add(spread);
        updateTabStyles();
    }

    private void registerPage(PassportPage page, Node node) {
        Scale pivotScale = new Scale(1.0, 1.0, 0.0, (PAGE_HEIGHT - 44.0) / 2.0);
        node.getTransforms().add(pivotScale);
        pageNodes.put(page, node);
        pageScales.put(page, pivotScale);
        rightPageContentHost.getChildren().add(node);
    }

    private VBox buildIdentityPage() {
        VBox page = new VBox(12.0);
        page.setMinSize(PAGE_WIDTH, PAGE_HEIGHT);
        page.setPrefSize(PAGE_WIDTH, PAGE_HEIGHT);
        page.setMaxSize(PAGE_WIDTH, PAGE_HEIGHT);
        page.setPadding(new Insets(22.0, 22.0, 20.0, 22.0));
        page.setStyle(PAGE_BG_STYLE);

        Label countryBanner = new Label("AIRLINE RESERVATION PASSPORT");
        countryBanner.setStyle(SUBHEADER_STYLE);

        Label pageTitle = new Label("Identity Page");
        pageTitle.setStyle(HEADER_STYLE);

        String initials = extractInitials(passenger == null ? null : passenger.getName());
        Label initialsLabel = new Label(initials);
        initialsLabel.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #D4AF37;");

        StackPane portrait = new StackPane(initialsLabel);
        portrait.setMinSize(78.0, 96.0);
        portrait.setPrefSize(78.0, 96.0);
        portrait.setMaxSize(78.0, 96.0);
        portrait.setStyle(
                "-fx-background-color: #0F2347; -fx-background-radius: 8; "
                        + "-fx-border-color: #D4AF37; -fx-border-radius: 8; -fx-border-width: 1.5;");

        Label nameVal = new Label(passenger == null ? "-" : safe(passenger.getName()));
        nameVal.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        nameVal.setWrapText(true);

        Label roleBadge = new Label(passenger == null ? "-" : safe(passenger.getRole()));
        roleBadge.setStyle(
                "-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #9A7B2C; "
                        + "-fx-background-color: #F4EAD0; -fx-background-radius: 5; -fx-padding: 2 8 2 8;");

        VBox nameBlock = new VBox(6.0, fieldLabel("FULL NAME"), nameVal, roleBadge);
        nameBlock.setAlignment(Pos.CENTER_LEFT);

        HBox topBio = new HBox(14.0, portrait, nameBlock);
        topBio.setAlignment(Pos.CENTER_LEFT);

        VBox fields = new VBox(
                10.0,
                infoPair("PASSPORT NUMBER", passenger == null ? "-" : safe(passenger.getPassport())),
                infoPair("NATIONALITY", passenger == null ? "-" : safe(passenger.getNationality())),
                goldRule(),
                infoPair("EMAIL", passenger == null ? "-" : safe(passenger.getEmail())),
                infoPair("PHONE", passenger == null ? "-" : safe(passenger.getPhone())),
                infoPair("PASSENGER ID", passenger == null ? "-" : safe(passenger.getId()))
        );

        page.getChildren().addAll(countryBanner, pageTitle, goldRule(), topBio, goldRule(), fields);
        return page;
    }

    private VBox buildDetailsPage() {
        VBox page = new VBox(12.0);
        page.setMinSize(PAGE_WIDTH, PAGE_HEIGHT - 44.0);
        page.setPrefSize(PAGE_WIDTH, PAGE_HEIGHT - 44.0);
        page.setMaxSize(PAGE_WIDTH, PAGE_HEIGHT - 44.0);
        page.setPadding(new Insets(22.0, 22.0, 12.0, 22.0));
        page.setStyle(PAGE_BG_STYLE);

        Label heading = new Label("Account & Travel Summary");
        heading.setStyle(HEADER_STYLE);

        if (passenger == null) {
            Label signedOut = new Label("Not signed in");
            signedOut.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
            StackPane emptyHolder = new StackPane(signedOut);
            VBox.setVgrow(emptyHolder, Priority.ALWAYS);
            page.getChildren().addAll(heading, goldRule(), emptyHolder);
            return page;
        }

        double roundedWallet = Math.round(passenger.getWalletBalance() * 100.0) / 100.0;
        walletValueLabel = new Label(String.format(Locale.ROOT, "$%.2f USD", roundedWallet));
        walletValueLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");

        Label addFundsToggle = new Label("+ Add Funds");
        addFundsToggle.setStyle(
                "-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: #0F2347; "
                        + "-fx-background-color: #E6C766; -fx-background-radius: 6; -fx-padding: 4 9 4 9;");
        addFundsToggle.setCursor(Cursor.HAND);

        Region wSpacer = new Region();
        HBox.setHgrow(wSpacer, Priority.ALWAYS);
        HBox walletRow = new HBox(10.0, new VBox(2.0, fieldLabel("WALLET BALANCE"), walletValueLabel), wSpacer, addFundsToggle);
        walletRow.setAlignment(Pos.CENTER_LEFT);

        VBox depositDrawer = buildInlineDepositDrawer();
        depositDrawer.setVisible(false);
        depositDrawer.setManaged(false);
        addFundsToggle.setOnMouseClicked(e -> {
            boolean show = !depositDrawer.isVisible();
            depositDrawer.setVisible(show);
            depositDrawer.setManaged(show);
            addFundsToggle.setText(show ? "Close" : "+ Add Funds");
        });

        List<String> bookings = passenger.getBookingIds();
        int totalBookings = bookings == null ? 0 : bookings.size();

        VBox recentBookingsBox = new VBox(4.0);
        if (bookings == null || bookings.isEmpty()) {
            Label none = new Label("-");
            none.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 11.5px; -fx-text-fill: #475569;");
            recentBookingsBox.getChildren().add(none);
        } else {
            int start = Math.max(0, bookings.size() - 5);
            for (int i = start; i < bookings.size(); i++) {
                Label idLabel = new Label("• " + safe(bookings.get(i)));
                idLabel.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 11.5px; -fx-text-fill: #0F172A;");
                recentBookingsBox.getChildren().add(idLabel);
            }
        }

        Label bookingsNote = new Label("Full history is available in My Bookings.");
        bookingsNote.setStyle("-fx-font-size: 10px; -fx-font-style: italic; -fx-text-fill: #64748B;");

        String discountText = (passenger instanceof Discountable d)
                ? String.format(Locale.ROOT, "%.0f%% off fares", d.getDiscountRate() * 100.0)
                : "Standard fare";
        VBox perksBox = new VBox(6.0, compactRow("Tier Discount", discountText));
        if (passenger instanceof VIPPassenger vip) {
            perksBox.getChildren().add(compactRow("Extra Baggage", vip.getExtraBaggage() + " kg"));
        } else if (passenger instanceof FrequentFlyer ff) {
            perksBox.getChildren().add(compactRow("Reward Miles", ff.getMiles() + " miles"));
        }

        page.getChildren().addAll(
                heading,
                goldRule(),
                walletRow,
                depositDrawer,
                new HBox(28.0,
                        infoPair("MEMBERSHIP", safe(passenger.getRole())),
                        infoPair("TOTAL BOOKINGS", String.valueOf(totalBookings))),
                goldRule(),
                fieldLabel("TIER PERKS"),
                perksBox,
                goldRule(),
                fieldLabel("RECENT BOOKING IDS (UP TO 5)"),
                recentBookingsBox,
                bookingsNote
        );
        return page;
    }

    private VBox buildInlineDepositDrawer() {
        TextField amountField = new TextField();
        amountField.setPromptText("Amount (USD)");
        amountField.setPrefWidth(120.0);
        amountField.setStyle(
                "-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; -fx-border-radius: 6; "
                        + "-fx-background-radius: 6; -fx-padding: 4 8 4 8; -fx-font-size: 11.5px;");

        Label feedback = new Label();
        feedback.setStyle("-fx-font-size: 10.5px;");
        feedback.setVisible(false);
        feedback.setManaged(false);

        Button depositBtn = new Button("Deposit");
        depositBtn.setStyle(
                "-fx-background-color: #0F2347; -fx-text-fill: #D4AF37; -fx-font-weight: bold; "
                        + "-fx-font-size: 11px; -fx-background-radius: 6; -fx-padding: 5 10 5 10;");
        depositBtn.setCursor(Cursor.HAND);

        Runnable doDeposit = () -> {
            String raw = amountField.getText();
            try {
                double amount = Double.parseDouble(raw == null ? "" : raw.trim());
                if (!Double.isFinite(amount) || amount <= 0.0) {
                    throw new IllegalArgumentException("Enter a valid positive number.");
                }
                if (onRequestAddFunds != null) {
                    amountField.clear();
                    feedback.setVisible(false);
                    feedback.setManaged(false);
                    close();
                    onRequestAddFunds.accept(amount);
                    return;
                }
                passenger.deposit(amount);
                refreshWalletBalance();
                amountField.clear();
                feedback.setText(String.format(Locale.ROOT, "Added $%.2f to wallet.", amount));
                feedback.setStyle("-fx-font-size: 10.5px; -fx-text-fill: #166534; -fx-font-weight: bold;");
                feedback.setVisible(true);
                feedback.setManaged(true);
                if (onWalletChanged != null) {
                    onWalletChanged.run();
                }
            } catch (RuntimeException ex) {
                String msg = ex instanceof NumberFormatException
                        ? "Enter a valid positive number."
                        : ex.getMessage();
                feedback.setText(msg);
                feedback.setStyle("-fx-font-size: 10.5px; -fx-text-fill: #991B1B; -fx-font-weight: bold;");
                feedback.setVisible(true);
                feedback.setManaged(true);
            }
        };
        depositBtn.setOnAction(e -> doDeposit.run());
        amountField.setOnAction(e -> doDeposit.run());

        HBox presets = new HBox(
                6.0,
                presetChip("+$100", "100", amountField),
                presetChip("+$250", "250", amountField),
                presetChip("+$500", "500", amountField));
        HBox inputRow = new HBox(8.0, amountField, depositBtn);
        inputRow.setAlignment(Pos.CENTER_LEFT);

        VBox drawer = new VBox(6.0, presets, inputRow, feedback);
        drawer.setStyle(
                "-fx-background-color: #F4EFE2; -fx-background-radius: 8; "
                        + "-fx-border-color: #E2D9C2; -fx-border-radius: 8; -fx-padding: 8 10 8 10;");
        return drawer;
    }

    private static Label presetChip(String text, String value, TextField target) {
        Label chip = new Label(text);
        chip.setStyle(
                "-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #0F2347; "
                        + "-fx-background-color: #FFFFFF; -fx-background-radius: 5; "
                        + "-fx-border-color: #CBD5E1; -fx-border-radius: 5; -fx-padding: 2 7 2 7;");
        chip.setCursor(Cursor.HAND);
        chip.setOnMouseClicked(e -> target.setText(value));
        return chip;
    }

    private VBox buildStampsPage() {
        VBox page = new VBox(6.0);
        page.setMinSize(PAGE_WIDTH, PAGE_HEIGHT - 44.0);
        page.setPrefSize(PAGE_WIDTH, PAGE_HEIGHT - 44.0);
        page.setMaxSize(PAGE_WIDTH, PAGE_HEIGHT - 44.0);
        page.setPadding(new Insets(18.0, 18.0, 8.0, 18.0));
        page.setStyle(PAGE_BG_STYLE);

        Label subtitle = new Label("IMMIGRATION ENDORSEMENTS");
        subtitle.setStyle(SUBHEADER_STYLE);
        Label heading = new Label("Travel Stamps");
        heading.setStyle(HEADER_STYLE);

        VBox headerBox = new VBox(2.0, subtitle, heading);
        headerBox.setMinHeight(42.0);
        headerBox.setPrefHeight(42.0);

        stampSubPageHost.setMinSize(STAMP_GRID_WIDTH, STAMP_GRID_HEIGHT);
        stampSubPageHost.setPrefSize(STAMP_GRID_WIDTH, STAMP_GRID_HEIGHT);
        stampSubPageHost.setMaxSize(STAMP_GRID_WIDTH, STAMP_GRID_HEIGHT);

        populateStampSubPages();

        stampPrevLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        stampNextLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #0F2347;");
        stampPagerLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        stampPrevLabel.setCursor(Cursor.HAND);
        stampNextLabel.setCursor(Cursor.HAND);

        stampPrevLabel.setOnMouseClicked(e -> switchStampSubPage(currentStampSubPage - 1));
        stampNextLabel.setOnMouseClicked(e -> switchStampSubPage(currentStampSubPage + 1));

        HBox pagerBar = new HBox(16.0, stampPrevLabel, stampPagerLabel, stampNextLabel);
        pagerBar.setAlignment(Pos.CENTER);
        updateStampPagerControls();

        page.getChildren().addAll(headerBox, stampSubPageHost, pagerBar);
        return page;
    }

    private void populateStampSubPages() {
        stampSubPages.clear();
        stampSubPageViews.clear();
        stampSubPageHost.getChildren().clear();

        List<StampRecord> raw = stampSource == null ? Collections.emptyList() : stampSource.stampsFor(passenger);
        List<StampRecord> deduped = deduplicateByCountry(raw);

        if (deduped.isEmpty()) {
            Label empty = new Label("No journeys yet");
            empty.setStyle("-fx-font-size: 13px; -fx-font-style: italic; -fx-text-fill: #64748B;");
            StackPane emptyPane = new StackPane(empty);
            emptyPane.setPrefSize(STAMP_GRID_WIDTH, STAMP_GRID_HEIGHT);
            stampSubPageHost.getChildren().add(emptyPane);
            return;
        }

        int totalSubPages = (deduped.size() + STAMPS_PER_PAGE - 1) / STAMPS_PER_PAGE;
        double cellW = STAMP_GRID_WIDTH / GRID_COLS;
        double cellH = STAMP_GRID_HEIGHT / GRID_ROWS;

        for (int p = 0; p < totalSubPages; p++) {
            int from = p * STAMPS_PER_PAGE;
            int to = Math.min(from + STAMPS_PER_PAGE, deduped.size());
            List<StampRecord> slice = deduped.subList(from, to);

            Pane gridPane = new Pane();
            gridPane.setMinSize(STAMP_GRID_WIDTH, STAMP_GRID_HEIGHT);
            gridPane.setPrefSize(STAMP_GRID_WIDTH, STAMP_GRID_HEIGHT);
            gridPane.setMaxSize(STAMP_GRID_WIDTH, STAMP_GRID_HEIGHT);
            gridPane.setStyle(PAGE_BG_STYLE);

            List<Integer> cells = new ArrayList<>();
            for (int c = 0; c < STAMPS_PER_PAGE; c++) {
                cells.add(c);
            }

            // Deterministic cell ordering seeded from the first record on this sub-page
            String pageSeed = slice.get(0).getBookingId() == null ? "BK-0000" : slice.get(0).getBookingId();
            Collections.shuffle(cells, new Random(pageSeed.hashCode()));

            List<StampView> views = new ArrayList<>();
            for (int i = 0; i < slice.size(); i++) {
                StampRecord rec = slice.get(i);
                StampView view = new StampView(rec);

                int cellIndex = cells.get(i);
                int col = cellIndex % GRID_COLS;
                int row = cellIndex / GRID_COLS;

                String recSeed = rec.getBookingId() == null ? "BK-0000" : rec.getBookingId();
                Random jitterRng = new Random(recSeed.hashCode() * 31L + cellIndex);

                double maxJitterX = Math.min(cellW * STAMP_JITTER_FRACTION, Math.max(0.0, (cellW - STAMP_WIDTH) / 2.0 - 4.0));
                double maxJitterY = Math.min(cellH * STAMP_JITTER_FRACTION, Math.max(0.0, (cellH - STAMP_HEIGHT) / 2.0 - 6.0));
                double jx = (jitterRng.nextDouble() * 2.0 - 1.0) * maxJitterX;
                double jy = (jitterRng.nextDouble() * 2.0 - 1.0) * maxJitterY;

                double baseX = col * cellW + (cellW - STAMP_WIDTH) / 2.0;
                double baseY = row * cellH + (cellH - STAMP_HEIGHT) / 2.0;

                view.setLayoutX(baseX + jx);
                view.setLayoutY(baseY + jy);

                gridPane.getChildren().add(view);
                views.add(view);
            }

            gridPane.setVisible(p == 0);
            stampSubPages.add(gridPane);
            stampSubPageViews.add(views);
            stampSubPageHost.getChildren().add(gridPane);
        }
        currentStampSubPage = 0;
    }

    private List<StampRecord> deduplicateByCountry(List<StampRecord> raw) {
        if (raw == null || raw.isEmpty()) {
            return Collections.emptyList();
        }
        List<StampRecord> sorted = new ArrayList<>();
        for (StampRecord r : raw) {
            if (r != null) {
                sorted.add(r);
            }
        }
        sorted.sort(Comparator.comparing(r -> r.getBookingId() == null ? "" : r.getBookingId()));

        Map<String, StampRecord> byCountry = new LinkedHashMap<>();
        for (StampRecord rec : sorted) {
            String key = (rec.getCountryCode() != null && !rec.getCountryCode().isBlank())
                    ? rec.getCountryCode().trim().toUpperCase(Locale.ROOT)
                    : safe(rec.getCountry()).toUpperCase(Locale.ROOT);
            byCountry.putIfAbsent(key, rec);
        }
        return new ArrayList<>(byCountry.values());
    }

    private void switchStampSubPage(int targetIndex) {
        if (turning || targetIndex < 0 || targetIndex >= stampSubPages.size() || targetIndex == currentStampSubPage) {
            return;
        }
        Pane current = stampSubPages.get(currentStampSubPage);
        Pane next = stampSubPages.get(targetIndex);
        boolean forward = targetIndex > currentStampSubPage;

        if (reduceMotion) {
            current.setVisible(false);
            next.setVisible(true);
            currentStampSubPage = targetIndex;
            updateStampPagerControls();
            return;
        }

        turning = true;
        Scale currentScale = new Scale(1.0, 1.0, 0.0, STAMP_GRID_HEIGHT / 2.0);
        Scale nextScale = new Scale(forward ? 1.0 : 0.0, 1.0, 0.0, STAMP_GRID_HEIGHT / 2.0);
        current.getTransforms().setAll(currentScale);
        next.getTransforms().setAll(nextScale);
        next.setVisible(true);

        Timeline flip;
        if (forward) {
            next.toBack();
            current.toFront();
            flip = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(currentScale.xProperty(), 1.0)),
                    new KeyFrame(scaledDuration(FLIP_PHASE_OUT_MS),
                            new KeyValue(currentScale.xProperty(), 0.0, Interpolator.EASE_IN))
            );
        } else {
            current.toBack();
            next.toFront();
            flip = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(nextScale.xProperty(), 0.0)),
                    new KeyFrame(scaledDuration(FLIP_PHASE_IN_MS),
                            new KeyValue(nextScale.xProperty(), 1.0, Interpolator.EASE_OUT))
            );
        }
        flip.setOnFinished(e -> {
            current.setVisible(false);
            current.getTransforms().clear();
            next.getTransforms().clear();
            currentStampSubPage = targetIndex;
            turning = false;
            updateStampPagerControls();
        });
        flip.play();
    }

    private void updateStampPagerControls() {
        int total = stampSubPages.size();
        boolean multiPage = total > 1;
        stampPrevLabel.setVisible(multiPage && currentStampSubPage > 0);
        stampNextLabel.setVisible(multiPage && currentStampSubPage < total - 1);
        stampPagerLabel.setVisible(multiPage);
        if (multiPage) {
            stampPagerLabel.setText((currentStampSubPage + 1) + " / " + total);
        }
    }

    private void triggerStampsAppearIfNeeded() {
        if (currentPage != PassportPage.STAMPS || stampsAnimatedOnce || stampSubPageViews.isEmpty()) {
            return;
        }
        stampsAnimatedOnce = true;
        List<StampView> views = stampSubPageViews.get(currentStampSubPage);
        if (reduceMotion) {
            for (StampView v : views) {
                v.setScaleX(1.0);
                v.setScaleY(1.0);
                v.setOpacity(STAMP_FINAL_OPACITY);
            }
            return;
        }

        for (int i = 0; i < views.size(); i++) {
            StampView v = views.get(i);
            v.setScaleX(1.4);
            v.setScaleY(1.4);
            v.setOpacity(0.0);

            ScaleTransition st = new ScaleTransition(scaledDuration(STAMP_IN_MS), v);
            st.setFromX(1.4);
            st.setFromY(1.4);
            st.setToX(1.0);
            st.setToY(1.0);
            st.setInterpolator(Interpolator.EASE_OUT);

            FadeTransition ft = new FadeTransition(scaledDuration(STAMP_IN_MS), v);
            ft.setFromValue(0.0);
            ft.setToValue(STAMP_FINAL_OPACITY);

            ParallelTransition pt = new ParallelTransition(st, ft);
            pt.setDelay(scaledDuration(i * STAMP_STAGGER_MS));
            pt.play();
        }
    }

    private VBox buildSettingsPage() {
        VBox page = new VBox(16.0);
        page.setMinSize(PAGE_WIDTH, PAGE_HEIGHT - 44.0);
        page.setPrefSize(PAGE_WIDTH, PAGE_HEIGHT - 44.0);
        page.setMaxSize(PAGE_WIDTH, PAGE_HEIGHT - 44.0);
        page.setPadding(new Insets(22.0, 22.0, 12.0, 22.0));
        page.setStyle(PAGE_BG_STYLE);

        Label heading = new Label("Settings");
        heading.setStyle(HEADER_STYLE);

        CheckBox reduceMotionCheck = new CheckBox("Reduce motion");
        reduceMotionCheck.setStyle("-fx-font-size: 13px; -fx-text-fill: #0F172A;");
        reduceMotionCheck.setSelected(reduceMotion);
        reduceMotionCheck.selectedProperty().addListener((obs, oldVal, newVal) -> reduceMotion = newVal);

        Label reduceHint = new Label("Disables page-flip and stamp animations.");
        reduceHint.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");

        Label speedValueLabel = new Label("Animation speed: 1.0x");
        speedValueLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        Slider speedSlider = new Slider(0.5, 1.5, 1.0);
        speedSlider.setShowTickMarks(true);
        speedSlider.setShowTickLabels(true);
        speedSlider.setMajorTickUnit(0.5);
        speedSlider.setMinorTickCount(4);
        speedSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            animationSpeed = Math.max(0.5, Math.min(1.5, newVal.doubleValue()));
            speedValueLabel.setText(String.format(Locale.ROOT, "Animation speed: %.2fx", animationSpeed));
        });

        Label resetLabel = new Label("Reset to defaults");
        resetLabel.setStyle(
                "-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #0F2347; "
                        + "-fx-underline: true; -fx-padding: 6 0 0 0;");
        resetLabel.setCursor(Cursor.HAND);
        resetLabel.setOnMouseClicked(e -> {
            reduceMotionCheck.setSelected(false);
            speedSlider.setValue(1.0);
        });

        page.getChildren().addAll(
                heading,
                goldRule(),
                new VBox(4.0, reduceMotionCheck, reduceHint),
                new VBox(6.0, speedValueLabel, speedSlider),
                resetLabel
        );
        return page;
    }

    private HBox buildTabStrip() {
        Label detailsTab = createTab("Details", PassportPage.DETAILS);
        Label stampsTab = createTab("Stamps", PassportPage.STAMPS);
        Label settingsTab = createTab("Settings", PassportPage.SETTINGS);

        HBox bar = new HBox(18.0, detailsTab, stampsTab, settingsTab);
        bar.setAlignment(Pos.CENTER);
        bar.setMinHeight(42.0);
        bar.setPrefHeight(42.0);
        bar.setMaxHeight(42.0);
        bar.setStyle("-fx-background-color: #F7F1E2; -fx-border-color: #E2D9C2; -fx-border-width: 1 0 0 0;");
        return bar;
    }

    private Label createTab(String title, PassportPage target) {
        Label tab = new Label(title);
        tab.setCursor(Cursor.HAND);
        tab.setOnMouseClicked(e -> switchToPage(target));
        tabLabels.put(target, tab);
        return tab;
    }

    private void switchToPage(PassportPage target) {
        if (turning || target == currentPage) {
            return;
        }
        Node currentNode = pageNodes.get(currentPage);
        Node nextNode = pageNodes.get(target);
        Scale currentScale = pageScales.get(currentPage);
        Scale nextScale = pageScales.get(target);
        boolean forward = target.ordinal() > currentPage.ordinal();

        if (reduceMotion) {
            currentNode.setVisible(false);
            nextScale.setX(1.0);
            nextNode.setVisible(true);
            currentPage = target;
            updateTabStyles();
            triggerStampsAppearIfNeeded();
            return;
        }

        turning = true;
        if (forward) {
            // Next page sits flat underneath; current page folds right-to-left into the spine,
            // then the back of the leaf unfolds onto the left page and fades out smoothly.
            nextScale.setX(1.0);
            nextNode.setVisible(true);
            nextNode.toBack();
            currentNode.toFront();

            rightFoldShadow.setTranslateX(PAGE_WIDTH - 24.0);
            rightFoldShadow.setOpacity(0.85);
            rightFoldShadow.setVisible(true);

            Timeline foldRightToSpine = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(currentScale.xProperty(), 1.0),
                            new KeyValue(rightFoldShadow.translateXProperty(), PAGE_WIDTH - 24.0),
                            new KeyValue(rightFoldShadow.opacityProperty(), 0.35)),
                    new KeyFrame(scaledDuration(FLIP_PHASE_OUT_MS),
                            new KeyValue(currentScale.xProperty(), 0.0, Interpolator.EASE_IN),
                            new KeyValue(rightFoldShadow.translateXProperty(), 0.0, Interpolator.EASE_IN),
                            new KeyValue(rightFoldShadow.opacityProperty(), 0.9))
            );
            foldRightToSpine.setOnFinished(e -> {
                currentNode.setVisible(false);
                currentScale.setX(1.0);
                rightFoldShadow.setVisible(false);

                leftLeafScale.setX(0.0);
                leftTurningLeaf.setOpacity(0.88);
                leftTurningLeaf.setVisible(true);
            });

            Timeline unfoldOntoLeft = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(leftLeafScale.xProperty(), 0.0),
                            new KeyValue(leftTurningLeaf.opacityProperty(), 0.88)),
                    new KeyFrame(scaledDuration(FLIP_PHASE_IN_MS),
                            new KeyValue(leftLeafScale.xProperty(), 1.0, Interpolator.EASE_OUT),
                            new KeyValue(leftTurningLeaf.opacityProperty(), 0.0, Interpolator.EASE_OUT))
            );

            SequentialTransition pageFlip = new SequentialTransition(foldRightToSpine, unfoldOntoLeft);
            pageFlip.setOnFinished(e -> {
                leftTurningLeaf.setVisible(false);
                currentPage = target;
                turning = false;
                updateTabStyles();
                triggerStampsAppearIfNeeded();
            });
            pageFlip.play();
        } else {
            // Backward flip: leaf lifts from the left into the spine, then the target page
            // unfolds left-to-right from the spine over the current right page.
            currentNode.toBack();
            nextScale.setX(0.0);
            nextNode.setVisible(true);
            nextNode.toFront();

            leftLeafScale.setX(0.9);
            leftTurningLeaf.setOpacity(0.5);
            leftTurningLeaf.setVisible(true);

            Timeline liftFromLeft = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(leftLeafScale.xProperty(), 0.9),
                            new KeyValue(leftTurningLeaf.opacityProperty(), 0.5)),
                    new KeyFrame(scaledDuration(FLIP_PHASE_IN_MS * 0.85),
                            new KeyValue(leftLeafScale.xProperty(), 0.0, Interpolator.EASE_IN),
                            new KeyValue(leftTurningLeaf.opacityProperty(), 0.9))
            );
            liftFromLeft.setOnFinished(e -> {
                leftTurningLeaf.setVisible(false);
                rightFoldShadow.setTranslateX(0.0);
                rightFoldShadow.setOpacity(0.9);
                rightFoldShadow.setVisible(true);
            });

            Timeline unfoldOntoRight = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(nextScale.xProperty(), 0.0),
                            new KeyValue(rightFoldShadow.translateXProperty(), 0.0),
                            new KeyValue(rightFoldShadow.opacityProperty(), 0.9)),
                    new KeyFrame(scaledDuration(FLIP_PHASE_OUT_MS),
                            new KeyValue(nextScale.xProperty(), 1.0, Interpolator.EASE_OUT),
                            new KeyValue(rightFoldShadow.translateXProperty(), PAGE_WIDTH - 24.0, Interpolator.EASE_OUT),
                            new KeyValue(rightFoldShadow.opacityProperty(), 0.0, Interpolator.EASE_OUT))
            );

            SequentialTransition pageFlip = new SequentialTransition(liftFromLeft, unfoldOntoRight);
            pageFlip.setOnFinished(e -> {
                rightFoldShadow.setVisible(false);
                currentNode.setVisible(false);
                currentPage = target;
                turning = false;
                updateTabStyles();
                triggerStampsAppearIfNeeded();
            });
            pageFlip.play();
        }
    }

    private void updateTabStyles() {
        for (Map.Entry<PassportPage, Label> entry : tabLabels.entrySet()) {
            entry.getValue().setStyle(entry.getKey() == currentPage ? TAB_ACTIVE_STYLE : TAB_INACTIVE_STYLE);
        }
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

    private Duration scaledDuration(double baseMs) {
        return Duration.millis(baseMs / animationSpeed);
    }

    private static Label fieldLabel(String text) {
        Label label = new Label(text);
        label.setStyle(KEY_STYLE);
        return label;
    }

    private static VBox infoPair(String label, String value) {
        Label val = new Label(value);
        val.setStyle(VAL_STYLE);
        val.setWrapText(true);
        return new VBox(2.0, fieldLabel(label), val);
    }

    private static HBox compactRow(String key, String value) {
        Label k = new Label(key);
        k.setStyle(KEY_STYLE);
        Label v = new Label(value);
        v.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(8.0, k, spacer, v);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static Region goldRule() {
        Region rule = new Region();
        rule.setPrefHeight(1.0);
        rule.setStyle("-fx-background-color: #D4AF37; -fx-opacity: 0.55;");
        return rule;
    }

    private static String extractInitials(String name) {
        if (name == null || name.isBlank()) {
            return "--";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase(Locale.ROOT);
    }

    private static String safe(String text) {
        return (text == null || text.isBlank()) ? "-" : text.trim();
    }
}
