package airline.ui;

import airline.exceptions.InvalidInputException;
import airline.users.FrequentFlyer;
import airline.users.Passenger;
import airline.users.Person;
import airline.users.RegularPassenger;
import airline.users.UserManager;
import airline.users.VIPPassenger;
import airline.users.Validator;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.geometry.Insets;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/**
 * Module 2 login and passenger registration panel backed by {@link UserManager} and {@link Validator}.
 */
public class LoginPanel extends StackPane {

    private static final double CARD_WIDTH = 410.0;
    private static final Color CARD_SHADOW = Color.rgb(15, 23, 42, 0.25);
    private static final AtomicInteger FALLBACK_PASSENGER_SEQ = new AtomicInteger(2100);

    private static final String ROOT_STYLE = "-fx-background-color: linear-gradient(to bottom right, #0B1626, #162B4D);";
    private static final String CARD_STYLE =
            "-fx-background-color: #FDFBF7; -fx-background-radius: 14; "
                    + "-fx-border-color: #D4AF37; -fx-border-radius: 14; -fx-border-width: 1.4; "
                    + "-fx-padding: 24;";
    private static final String TITLE_STYLE = "-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #0F2347;";
    private static final String SUBTITLE_STYLE = "-fx-font-size: 11.5px; -fx-text-fill: #64748B;";
    private static final String FIELD_LABEL_STYLE = "-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #334155;";
    private static final String INPUT_STYLE =
            "-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; -fx-border-radius: 7; "
                    + "-fx-background-radius: 7; -fx-padding: 7 10 7 10; -fx-font-size: 12.5px;";
    private static final String PRIMARY_BTN_STYLE =
            "-fx-background-color: #0F2347; -fx-text-fill: #F8FAFC; -fx-font-weight: bold; "
                    + "-fx-font-size: 13px; -fx-background-radius: 8; -fx-padding: 9 16 9 16;";
    private static final String TAB_ACTIVE_STYLE =
            "-fx-background-color: #0F2347; -fx-text-fill: #D4AF37; -fx-font-weight: bold; "
                    + "-fx-font-size: 12px; -fx-background-radius: 7; -fx-padding: 6 16 6 16;";
    private static final String TAB_INACTIVE_STYLE =
            "-fx-background-color: transparent; -fx-text-fill: #475569; -fx-font-weight: bold; "
                    + "-fx-font-size: 12px; -fx-background-radius: 7; -fx-padding: 6 16 6 16;";
    private static final String ERROR_STYLE =
            "-fx-background-color: #FEE2E2; -fx-text-fill: #991B1B; -fx-background-radius: 7; "
                    + "-fx-border-color: #FCA5A5; -fx-border-radius: 7; -fx-padding: 8 10 8 10; "
                    + "-fx-font-size: 11.5px;";
    private static final String SUCCESS_STYLE =
            "-fx-background-color: #DCFCE7; -fx-text-fill: #166534; -fx-background-radius: 7; "
                    + "-fx-border-color: #86EFAC; -fx-border-radius: 7; -fx-padding: 8 10 8 10; "
                    + "-fx-font-size: 11.5px;";

    private final UserManager userManager;
    private final Consumer<Person> onAuthSuccess;
    private final Supplier<String> passengerIdSupplier;

    private final Button loginTabBtn = new Button("Sign In");
    private final Button registerTabBtn = new Button("Register");
    private final VBox loginForm = new VBox(11.0);
    private final VBox registerForm = new VBox(9.0);
    private final Label statusBanner = new Label();

    private final TextField loginEmailField = new TextField();
    private final PasswordField loginPasswordField = new PasswordField();

    private final TextField regNameField = new TextField();
    private final TextField regEmailField = new TextField();
    private final TextField regPhoneField = new TextField();
    private final PasswordField regPasswordField = new PasswordField();
    private final TextField regPassportField = new TextField();
    private final TextField regNationalityField = new TextField();
    private final ComboBox<String> regTierBox = new ComboBox<>();

    /**
     * Creates a login and registration panel using a default fallback ID generator until M5's IdGenerator is wired.
     */
    public LoginPanel(UserManager userManager, Consumer<Person> onAuthSuccess) {
        this(userManager, onAuthSuccess, () -> "PS-" + FALLBACK_PASSENGER_SEQ.incrementAndGet());
    }

    /**
     * Creates a login and registration panel with an explicit passenger ID supplier (e.g., {@code () -> IdGenerator.next("PS", 2001)}).
     */
    public LoginPanel(
            UserManager userManager,
            Consumer<Person> onAuthSuccess,
            Supplier<String> passengerIdSupplier) {
        this.userManager = Objects.requireNonNull(userManager, "UserManager cannot be null.");
        this.onAuthSuccess = Objects.requireNonNull(onAuthSuccess, "onAuthSuccess callback cannot be null.");
        this.passengerIdSupplier = Objects.requireNonNull(passengerIdSupplier, "passengerIdSupplier cannot be null.");

        setStyle(ROOT_STYLE);
        setPadding(new Insets(28.0));

        VBox card = new VBox(14.0);
        card.setMinWidth(CARD_WIDTH);
        card.setPrefWidth(CARD_WIDTH);
        card.setMaxWidth(CARD_WIDTH);
        card.setMaxHeight(USE_PREF_SIZE);
        card.setStyle(CARD_STYLE);
        card.setEffect(new DropShadow(24.0, 0.0, 10.0, CARD_SHADOW));

        Label brand = new Label("AIRLINE RESERVATION");
        brand.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #9A7B2C;");

        Label title = new Label("Passenger & Staff Portal");
        title.setStyle(TITLE_STYLE);

        Label subtitle = new Label("Sign in with your account or register a new passenger profile.");
        subtitle.setStyle(SUBTITLE_STYLE);
        subtitle.setWrapText(true);

        HBox tabBar = buildModeTabs();

        statusBanner.setWrapText(true);
        statusBanner.setMaxWidth(Double.MAX_VALUE);
        hideBanner();

        buildLoginForm();
        buildRegisterForm();

        StackPane formContainer = new StackPane(loginForm, registerForm);
        card.getChildren().addAll(new VBox(2.0, brand, title, subtitle), tabBar, statusBanner, formContainer);
        getChildren().add(card);

        showLoginMode();
    }

    public void applyTheme(Theme theme) {
        if (theme != null) {
            setStyle(theme.rootGradientStyle());
        }
    }

    private HBox buildModeTabs() {
        loginTabBtn.setMaxWidth(Double.MAX_VALUE);
        registerTabBtn.setMaxWidth(Double.MAX_VALUE);
        loginTabBtn.setCursor(Cursor.HAND);
        registerTabBtn.setCursor(Cursor.HAND);
        HBox.setHgrow(loginTabBtn, Priority.ALWAYS);
        HBox.setHgrow(registerTabBtn, Priority.ALWAYS);

        loginTabBtn.setOnAction(e -> showLoginMode());
        registerTabBtn.setOnAction(e -> showRegisterMode());

        HBox bar = new HBox(6.0, loginTabBtn, registerTabBtn);
        bar.setStyle("-fx-background-color: #EFE8D6; -fx-background-radius: 9; -fx-padding: 4;");
        return bar;
    }

    private void buildLoginForm() {
        loginEmailField.setPromptText("you@example.com");
        loginEmailField.setStyle(INPUT_STYLE);

        loginPasswordField.setPromptText("Enter password");
        loginPasswordField.setStyle(INPUT_STYLE);
        loginPasswordField.setOnAction(e -> handleLogin());

        Button submitBtn = new Button("Sign In");
        submitBtn.setStyle(PRIMARY_BTN_STYLE);
        submitBtn.setMaxWidth(Double.MAX_VALUE);
        submitBtn.setCursor(Cursor.HAND);
        submitBtn.setOnAction(e -> handleLogin());

        Label demoCaption = new Label("QUICK DEMO SIGN-IN");
        demoCaption.setStyle("-fx-font-size: 9.5px; -fx-font-weight: bold; -fx-text-fill: #94A3B8; "
                + "-fx-padding: 6 0 0 0;");

        HBox demoPills = new HBox(6.0,
                demoPill("Admin", "admin@airline.com", "admin123", "#0F2347", "#D4AF37"),
                demoPill("VIP", "eiad@airline.com", "pass1234", "#FEF3C7", "#92400E"),
                demoPill("Frequent", "omar@airline.com", "pass1234", "#DBEAFE", "#1E3A8A"),
                demoPill("Regular", "sara@airline.com", "pass1234", "#E2E8F0", "#334155"));

        loginForm.getChildren().addAll(
                labeledField("Email", loginEmailField),
                labeledField("Password", loginPasswordField),
                submitBtn,
                demoCaption,
                demoPills
        );
    }

    private Button demoPill(String label, String email, String password, String bgHex, String fgHex) {
        Button pill = new Button(label);
        pill.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(pill, Priority.ALWAYS);
        pill.setCursor(Cursor.HAND);
        pill.setStyle("-fx-background-color: " + bgHex + "; -fx-text-fill: " + fgHex
                + "; -fx-font-size: 10.5px; -fx-font-weight: bold; -fx-background-radius: 7; "
                + "-fx-padding: 6 8 6 8;");
        pill.setOnAction(e -> {
            loginEmailField.setText(email);
            loginPasswordField.setText(password);
            handleLogin();
        });
        return pill;
    }

    private void buildRegisterForm() {
        regNameField.setPromptText("Full name");
        regNameField.setStyle(INPUT_STYLE);

        regEmailField.setPromptText("you@example.com");
        regEmailField.setStyle(INPUT_STYLE);

        regPhoneField.setPromptText("+201012345678");
        regPhoneField.setStyle(INPUT_STYLE);

        regPasswordField.setPromptText("At least 6 characters");
        regPasswordField.setStyle(INPUT_STYLE);

        regPassportField.setPromptText("e.g. EG123456");
        regPassportField.setStyle(INPUT_STYLE);

        regNationalityField.setPromptText("e.g. Egyptian");
        regNationalityField.setStyle(INPUT_STYLE);

        Label tierNote = new Label("New accounts start as Regular \u00B7 Upgrade tiers via loyalty & miles.");
        tierNote.setWrapText(true);
        tierNote.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B; -fx-font-style: italic;");

        HBox passportRow = new HBox(10.0,
                labeledField("Passport", regPassportField),
                labeledField("Nationality", regNationalityField));
        HBox.setHgrow(passportRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(passportRow.getChildren().get(1), Priority.ALWAYS);

        Button registerBtn = new Button("Create Account");
        registerBtn.setStyle(PRIMARY_BTN_STYLE);
        registerBtn.setMaxWidth(Double.MAX_VALUE);
        registerBtn.setCursor(Cursor.HAND);
        registerBtn.setOnAction(e -> handleRegister());

        registerForm.getChildren().addAll(
                labeledField("Full Name", regNameField),
                labeledField("Email", regEmailField),
                labeledField("Phone", regPhoneField),
                labeledField("Password", regPasswordField),
                passportRow,
                tierNote,
                registerBtn
        );
    }

    private void handleLogin() {
        hideBanner();
        try {
            Person user = userManager.login(loginEmailField.getText(), loginPasswordField.getText());
            loginPasswordField.clear();
            showSuccess("Welcome back, " + user.getName() + " (" + user.getRole() + ").");
            onAuthSuccess.accept(user);
        } catch (InvalidInputException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleRegister() {
        hideBanner();
        try {
            String rawPassword = regPasswordField.getText();
            Validator.validatePassword(rawPassword);

            String id = passengerIdSupplier.get();
            String name = regNameField.getText();
            String email = regEmailField.getText();
            String phone = regPhoneField.getText();
            String hash = Person.hashPassword(rawPassword);
            String passport = regPassportField.getText();
            String nationality = regNationalityField.getText();

            // Public self-registration always creates a RegularPassenger (no free VIP/Frequent tiers)
            Passenger passenger = new RegularPassenger(
                    id, name, email, phone, hash, passport, nationality);

            userManager.register(passenger);
            clearRegistrationFields();
            showSuccess("Account created (" + passenger.getId() + "). Signed in as " + passenger.getName() + ".");
            onAuthSuccess.accept(passenger);
        } catch (InvalidInputException ex) {
            showError(ex.getMessage());
        }
    }

    private static Passenger createPassengerByTier(
            String tier,
            String id,
            String name,
            String email,
            String phone,
            String passwordHash,
            String passport,
            String nationality) {
        if (tier != null && tier.startsWith("VIP")) {
            return new VIPPassenger(id, name, email, phone, passwordHash, passport, nationality);
        }
        if (tier != null && tier.startsWith("Frequent")) {
            return new FrequentFlyer(id, name, email, phone, passwordHash, passport, nationality);
        }
        return new RegularPassenger(id, name, email, phone, passwordHash, passport, nationality);
    }

    private void clearRegistrationFields() {
        regNameField.clear();
        regEmailField.clear();
        regPhoneField.clear();
        regPasswordField.clear();
        regPassportField.clear();
        regNationalityField.clear();
        regTierBox.setValue("Regular");
    }

    private void showLoginMode() {
        hideBanner();
        loginForm.setVisible(true);
        loginForm.setManaged(true);
        registerForm.setVisible(false);
        registerForm.setManaged(false);
        loginTabBtn.setStyle(TAB_ACTIVE_STYLE);
        registerTabBtn.setStyle(TAB_INACTIVE_STYLE);
    }

    private void showRegisterMode() {
        hideBanner();
        loginForm.setVisible(false);
        loginForm.setManaged(false);
        registerForm.setVisible(true);
        registerForm.setManaged(true);
        loginTabBtn.setStyle(TAB_INACTIVE_STYLE);
        registerTabBtn.setStyle(TAB_ACTIVE_STYLE);
    }

    private void showError(String message) {
        statusBanner.setText(message == null || message.isBlank() ? "Invalid input." : message);
        statusBanner.setStyle(ERROR_STYLE);
        statusBanner.setVisible(true);
        statusBanner.setManaged(true);
    }

    private void showSuccess(String message) {
        statusBanner.setText(message);
        statusBanner.setStyle(SUCCESS_STYLE);
        statusBanner.setVisible(true);
        statusBanner.setManaged(true);
    }

    private void hideBanner() {
        statusBanner.setVisible(false);
        statusBanner.setManaged(false);
    }

    private static VBox labeledField(String labelText, javafx.scene.Node field) {
        Label label = new Label(labelText);
        label.setStyle(FIELD_LABEL_STYLE);
        return new VBox(4.0, label, field);
    }
}
