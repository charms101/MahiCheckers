package checkers.auth;

import checkers.audio.AudioManager;
import checkers.theme.ThemeManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

import java.util.function.Consumer;

// =============================================================================
// LoginUI.java
// ITEM 6: This screen sets the REFERENCE background style for the entire app.
//         HomePageUI, TutorialUI, WinnerUI, and GameUI all fall back to
//         assets.loginBackground() when their own dedicated background is absent,
//         ensuring a visually consistent experience across all screens.
// FUTURE: To change the shared background, replace login-background.png in the
//         theme folder. All screens that fall back to it will update automatically.
// =============================================================================

public class LoginUI {
    private final StackPane root;
    private boolean createMode;

    public LoginUI(AccountManager accountManager, ThemeManager themeManager, AudioManager audioManager, Consumer<String> onLoginSuccess) {
        root = new StackPane();
        root.setStyle("""
                -fx-background-color:
                    linear-gradient(to bottom right, #1a0a00 0%, #2d1b0e 60%, #1a0000 100%);
                """);

        ThemeManager.ThemeAssets assets = themeManager.getAssets();
        if (assets.loginBackground() != null) {
            ImageView background = new ImageView(assets.loginBackground());
            background.setPreserveRatio(false);
            background.fitWidthProperty().bind(root.widthProperty());
            background.fitHeightProperty().bind(root.heightProperty());
            root.getChildren().add(background);
        } else {
            root.getChildren().add(createCheckerPattern());
        }

        VBox shell = new VBox(22);
        shell.setAlignment(Pos.CENTER);
        shell.setPadding(new Insets(40));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button musicToggle = new Button(audioManager.isMusicEnabled() ? "Music: On" : "Music: Off");
        musicToggle.setOnAction(event -> {
            audioManager.toggleMusic();
            musicToggle.setText(audioManager.isMusicEnabled() ? "Music: On" : "Music: Off");
        });
        musicToggle.setStyle("""
                -fx-background-color: rgba(255,255,255,0.08);
                -fx-text-fill: #d8c0a0;
                -fx-font-size: 13px;
                -fx-font-weight: 900;
                -fx-background-radius: 12;
                """);
        HBox topBar = new HBox(spacer, musicToggle);
        topBar.setAlignment(Pos.CENTER_RIGHT);

        HBox logoPieces = new HBox(12,
                createLogoPiece("#d45c46"),
                createLogoPiece("#232323"),
                createLogoPiece("#d45c46"));
        logoPieces.setAlignment(Pos.CENTER);

        Label title = new Label("CHECKERS");
        title.setStyle("""
                -fx-font-size: 38px;
                -fx-font-weight: 900;
                -fx-text-fill: #f8f1e4;
                -fx-letter-spacing: 1px;
                """);

        Label subtitle = new Label("THE CLASSIC BOARD GAME");
        subtitle.setStyle("""
                -fx-font-size: 14px;
                -fx-font-weight: bold;
                -fx-text-fill: #c89215;
                -fx-letter-spacing: 2px;
                """);

        VBox logo = new VBox(10, logoPieces, title, subtitle);
        logo.setAlignment(Pos.CENTER);

        VBox card = new VBox(0);
        card.setMaxWidth(420);
        card.setStyle("""
                -fx-background-color: rgba(20, 10, 0, 0.88);
                -fx-background-radius: 20;
                -fx-border-color: rgba(202, 161, 119, 0.24);
                -fx-border-radius: 20;
                """);

        Button signInTab = buildTabButton("SIGN IN");
        Button createTab = buildTabButton("CREATE ACCOUNT");

        TextField usernameField = new TextField();
        usernameField.setPromptText("Enter your username");
        styleField(usernameField);

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Enter your password");
        styleField(passwordField);

        Label feedback = new Label(" ");
        feedback.setWrapText(true);
        feedback.setStyle("""
                -fx-text-fill: #ff8a80;
                -fx-font-size: 12px;
                -fx-padding: 0 0 8 0;
                """);

        Button submitButton = new Button("SIGN IN");
        submitButton.setMaxWidth(Double.MAX_VALUE);
        submitButton.setStyle("""
                -fx-background-color: linear-gradient(to bottom, #b58863, #9b7452);
                -fx-text-fill: #1b120d;
                -fx-font-size: 18px;
                -fx-font-weight: 900;
                -fx-background-radius: 10;
                -fx-padding: 15 18 15 18;
                """);

        Runnable refreshTabs = () -> {
            styleTab(signInTab, !createMode);
            styleTab(createTab, createMode);
            submitButton.setText(createMode ? "CREATE ACCOUNT" : "SIGN IN");
        };

        signInTab.setOnAction(event -> {
            createMode = false;
            refreshTabs.run();
        });
        createTab.setOnAction(event -> {
            createMode = true;
            refreshTabs.run();
        });

        submitButton.setOnAction(event -> {
            try {
                if (createMode) {
                    boolean created = accountManager.createAccount(usernameField.getText(), passwordField.getText());
                    if (created) {
                        feedback.setText("Account created. Signing you in...");
                        onLoginSuccess.accept(usernameField.getText().trim());
                    } else {
                        feedback.setText("That username is already taken.");
                    }
                } else {
                    boolean authenticated = accountManager.authenticate(usernameField.getText(), passwordField.getText());
                    if (authenticated) {
                        feedback.setText("Login successful.");
                        onLoginSuccess.accept(usernameField.getText().trim());
                    } else {
                        feedback.setText("Username or password is incorrect.");
                    }
                }
            } catch (IllegalArgumentException exception) {
                feedback.setText(exception.getMessage());
            }
        });

        VBox form = new VBox(12,
                buildFieldLabel("USERNAME"),
                usernameField,
                buildFieldLabel("PASSWORD"),
                passwordField,
                feedback,
                submitButton);
        form.setPadding(new Insets(22, 28, 28, 28));

        HBox tabs = new HBox(signInTab, createTab);
        tabs.setAlignment(Pos.CENTER);
        signInTab.setMaxWidth(Double.MAX_VALUE);
        createTab.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(signInTab, javafx.scene.layout.Priority.ALWAYS);
        HBox.setHgrow(createTab, javafx.scene.layout.Priority.ALWAYS);

        card.getChildren().addAll(tabs, form);
        refreshTabs.run();

        shell.getChildren().addAll(topBar, logo, card);
        root.getChildren().add(shell);
    }

    public Parent getView() {
        return root;
    }

    private GridPane createCheckerPattern() {
        GridPane grid = new GridPane();
        grid.setOpacity(0.08);
        grid.prefWidthProperty().bind(root.widthProperty());
        grid.prefHeightProperty().bind(root.heightProperty());

        for (int row = 0; row < 24; row++) {
            for (int col = 0; col < 36; col++) {
                Region square = new Region();
                square.setMinSize(48, 48);
                square.setPrefSize(48, 48);
                square.setStyle("-fx-background-color: " + (((row + col) % 2 == 0) ? "#7a583d" : "#5f412d") + ";");
                grid.add(square, col, row);
            }
        }
        return grid;
    }

    private Circle createLogoPiece(String color) {
        Circle circle = new Circle(17);
        circle.setFill(Color.web(color));
        circle.setStyle("-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.45), 16, 0.3, 0, 5);");
        return circle;
    }

    private Label buildFieldLabel(String text) {
        Label label = new Label(text);
        label.setStyle("""
                -fx-font-size: 12px;
                -fx-font-weight: bold;
                -fx-text-fill: #b89a76;
                -fx-letter-spacing: 1px;
                """);
        return label;
    }

    private void styleField(TextField field) {
        field.setStyle("""
                -fx-background-color: rgba(255, 255, 255, 0.05);
                -fx-text-fill: #efe4d2;
                -fx-prompt-text-fill: #8f7b68;
                -fx-background-radius: 10;
                -fx-border-radius: 10;
                -fx-border-color: rgba(181, 136, 99, 0.26);
                -fx-padding: 14 16 14 16;
                -fx-font-size: 16px;
                """);
    }

    private Button buildTabButton(String text) {
        Button button = new Button(text);
        button.setMinHeight(44);
        button.setStyle("-fx-background-radius: 16 16 0 0; -fx-font-weight: bold; -fx-font-size: 13px;");
        return button;
    }

    private void styleTab(Button button, boolean active) {
        if (active) {
            button.setStyle("""
                    -fx-background-color: rgba(181, 136, 99, 0.18);
                    -fx-border-color: transparent transparent #c9a177 transparent;
                    -fx-border-width: 0 0 2 0;
                    -fx-background-radius: 16 16 0 0;
                    -fx-text-fill: #e8d5bc;
                    -fx-font-weight: bold;
                    -fx-font-size: 13px;
                    """);
        } else {
            button.setStyle("""
                    -fx-background-color: rgba(0, 0, 0, 0.18);
                    -fx-border-color: transparent;
                    -fx-background-radius: 16 16 0 0;
                    -fx-text-fill: #7f6754;
                    -fx-font-weight: bold;
                    -fx-font-size: 13px;
                    """);
        }
    }
}
