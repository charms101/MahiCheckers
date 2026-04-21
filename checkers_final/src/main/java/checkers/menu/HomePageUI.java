package checkers.menu;

// =============================================================================
// HomePageUI.java
// CHANGES:
//   1. ITEM 1:  Section header buttons (Play vs Computer, Local 2-Player, etc.)
//               styled with beige #F5F5DC, dark text for contrast, hover darkens.
//   2. ITEM 3:  "Play vs Computer" difficulty section defaults to COLLAPSED (false).
//               Only expands when the user explicitly clicks "Play vs Computer".
//               All other sections default to collapsed.
//   3. ITEM 4:  Theme selection opens inline within the accordion (not a new window).
//               No screen resize or minimize occurs.
//   4. ITEM 5:  Main content wrapped in a ScrollPane so nothing is ever clipped.
//   5. ITEM 6:  Background image (loginBackground) used on home page for consistency.
// WHY:  Fixes dropdown, theme, scroll and styling bugs reported in requirements.
// FUTURE: To change the beige colour, update BUTTON_BEIGE and BUTTON_HOVER_BEIGE.
// =============================================================================

import checkers.auth.AccountManager;
import checkers.audio.AudioManager;
import checkers.game.GameMode;
import checkers.model.GameConfig;
import checkers.theme.ThemeManager;
import checkers.ui.AppDialogs;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

import java.util.List;
import java.util.function.Consumer;

public class HomePageUI {

    // ITEM 1: Beige colour constants — change these two lines to restyle all section buttons.
    private static final String BUTTON_BEIGE       = "#F5F5DC"; // rgb(245, 245, 220)
    private static final String BUTTON_HOVER_BEIGE = "#DDD8BC"; // slightly darker on hover

    private final StackPane root = new StackPane();
    private final VBox mainColumn = new VBox(18);
    private final ThemeManager themeManager;
    private final AudioManager audioManager;
    private final Consumer<GameConfig> onStartGame;
    private final Consumer<String> onShowHostGame;
    private final Consumer<String> onShowJoinGame;
    private final Consumer<String> onTutorial;
    private final Runnable onLogout;
    private final Consumer<String> onRefreshHome;
    private final AccountManager accountManager;
    private final Label userLabel = new Label();
    private String username;

    public HomePageUI(String initialUsername,
                      AccountManager accountManager,
                      ThemeManager themeManager,
                      AudioManager audioManager,
                      Consumer<GameConfig> onStartGame,
                      Consumer<String> onShowHostGame,
                      Consumer<String> onShowJoinGame,
                      Consumer<String> onTutorial,
                      Runnable onLogout,
                      Consumer<String> onRefreshHome) {
        this.username = initialUsername;
        this.accountManager = accountManager;
        this.themeManager = themeManager;
        this.audioManager = audioManager;
        this.onStartGame = onStartGame;
        this.onShowHostGame = onShowHostGame;
        this.onShowJoinGame = onShowJoinGame;
        this.onTutorial = onTutorial;
        this.onLogout = onLogout;
        this.onRefreshHome = onRefreshHome;

        ThemeManager.ThemePalette palette = themeManager.getPalette();
        ThemeManager.ThemeAssets assets = themeManager.getAssets();

        // ITEM 6: Consistent background — use loginBackground on home page too
        root.setStyle("-fx-background-color: #220d01;");
        Image bg = assets.loginBackground() != null ? assets.loginBackground() : assets.menuBackground();
        if (bg != null) {
            ImageView background = createBackgroundImage(bg);
            root.getChildren().add(background);
        }

        BorderPane overlay = new BorderPane();
        overlay.setTop(buildHeader());
        overlay.setCenter(buildScrollableCenter()); // ITEM 5: wrapped in ScrollPane
        root.getChildren().add(overlay);

        refreshUserLabel();
        mainColumn.getChildren().addAll(
                buildStatsRow(),
                buildSoloSection(palette),    // ITEM 3: collapsed by default
                buildLocalSection(palette),
                buildOnlineSection(palette),
                buildThemeSection(palette),   // ITEM 4: inline accordion, no new window
                buildBottomButtons(palette)
        );
    }

    public Parent getView() {
        return root;
    }

    private Parent buildHeader() {
        BorderPane header = new BorderPane();
        header.setPadding(new Insets(18, 22, 16, 22));
        header.setStyle("""
                -fx-background-color: rgba(16, 8, 2, 0.80);
                -fx-border-color: transparent transparent rgba(149, 95, 58, 0.45) transparent;
                -fx-border-width: 0 0 1 0;
                """);

        Label title = new Label("CHECKERS");
        title.setStyle("-fx-text-fill: #f2dfc3; -fx-font-size: 22px; -fx-font-weight: 900;");

        userLabel.setOnMouseClicked(event -> renameUser());
        userLabel.setStyle("-fx-text-fill: #d8c0a0; -fx-font-size: 15px; -fx-font-weight: bold;");

        Button musicToggle = buildMusicToggle();
        HBox right = new HBox(12, musicToggle, userLabel);
        right.setAlignment(Pos.CENTER_RIGHT);

        header.setLeft(title);
        header.setRight(right);
        return header;
    }

    /**
     * ITEM 5: Wraps mainColumn in a ScrollPane so all content is reachable
     * on small screens.  The ScrollPane is transparent so the background shows.
     */
    private Parent buildScrollableCenter() {
        StackPane inner = new StackPane(mainColumn);
        inner.setPadding(new Insets(28, 24, 36, 24));
        mainColumn.setMaxWidth(700);
        mainColumn.setFillWidth(true);

        ScrollPane scrollPane = new ScrollPane(inner);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        // Make ScrollPane transparent so background image shows through
        scrollPane.setStyle("""
                -fx-background: transparent;
                -fx-background-color: transparent;
                -fx-border-color: transparent;
                """);
        scrollPane.getStyleClass().add("transparent-scroll");
        return scrollPane;
    }

    private Parent buildStatsRow() {
        HBox row = new HBox(12,
                buildStatCard("0", "WINS", "#45bd73"),
                buildStatCard("0", "LOSSES", "#ef6c5b"),
                buildStatCard("0", "DRAWS", "#f0b34b"));
        row.setAlignment(Pos.CENTER);
        return row;
    }

    private VBox buildStatCard(String value, String label, String color) {
        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 26px; -fx-font-weight: 900;");

        Label labelText = new Label(label);
        labelText.setStyle("-fx-text-fill: #8d7763; -fx-font-size: 12px; -fx-font-weight: bold;");

        VBox card = new VBox(4, valueLabel, labelText);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(16, 38, 14, 38));
        card.setStyle("""
                -fx-background-color: rgba(255,255,255,0.05);
                -fx-border-color: rgba(255,255,255,0.08);
                -fx-border-radius: 14;
                -fx-background-radius: 14;
                """);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    /**
     * ITEM 3: Solo section is collapsed by default (expandedInitially = false).
     * It only shows difficulty options when the user clicks "Play vs Computer".
     * Previously it was expanded (true) regardless of which button was clicked.
     */
    private VBox buildSoloSection(ThemeManager.ThemePalette palette) {
        VBox content = new VBox(14,
                buildDifficultyRow("Easy", "Random moves", "#1d4421", "#29c365",
                        () -> startGame(GameMode.SOLO_EASY)),
                buildDifficultyRow("Medium", "Heuristic AI", "#5c3302", "#f7a31a",
                        () -> startGame(GameMode.SOLO_MEDIUM)),
                buildDifficultyRow("Hard", "Minimax AI", "#5a190d", "#ff6356",
                        () -> startGame(GameMode.SOLO_HARD))
        );
        // CHANGED: was `true` — now false so it only opens on explicit click (ITEM 3)
        return buildExpandableSection(
                "Play vs Computer",
                "Choose your difficulty",
                "#6d4a2d",
                "#a98a68",
                content,
                false  // collapsed until user clicks this section
        );
    }

    private VBox buildLocalSection(ThemeManager.ThemePalette palette) {
        VBox content = new VBox(buildActionCard("Start Local Match", "Pass the device between turns", "#5b1f12", "#c9715b",
                () -> startGame(GameMode.LOCAL)));
        return buildExpandableSection(
                "Local 2-Player",
                "Pass the device between turns",
                "#4b1d12",
                "#8b523f",
                content,
                false
        );
    }

    private VBox buildOnlineSection(ThemeManager.ThemePalette palette) {
        HBox actions = new HBox(16,
                buildActionCard("Host Game", "Create a room", "#252a31", "#3797eb", this::hostOnlineGame),
                buildActionCard("Join Game", "Enter host IP", "#252a31", "#3797eb", this::joinOnlineGame)
        );
        actions.setAlignment(Pos.CENTER);
        return buildExpandableSection(
                "Play Online",
                "Host or join a game",
                "#273646",
                "#326fa7",
                actions,
                false
        );
    }

    /**
     * ITEM 4: Theme section opens inline (accordion pattern).
     * Selecting a theme applies it in-place without opening a new window
     * or resizing the main window — the bug was caused by showDialog calls
     * that could minimize the main stage. Inline cards avoid that entirely.
     */
    private VBox buildThemeSection(ThemeManager.ThemePalette palette) {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        grid.getColumnConstraints().addAll(new ColumnConstraints(), new ColumnConstraints());
        for (ColumnConstraints constraints : grid.getColumnConstraints()) {
            constraints.setHgrow(Priority.ALWAYS);
            constraints.setFillWidth(true);
        }

        List<String> themes = List.of("Default", "Wood", "Garden", "Pastel");
        for (int index = 0; index < themes.size(); index++) {
            String themeName = themes.get(index);
            grid.add(buildThemeCard(themeName), index % 2, index / 2);
        }

        return buildExpandableSection(
                "Board Theme",
                "Currently: " + themeManager.getCurrentTheme(),
                "#4a2146",
                "#9250a1",
                grid,
                false
        );
    }

    private HBox buildBottomButtons(ThemeManager.ThemePalette palette) {
        Button tutorialButton = new Button("HOW TO PLAY");
        tutorialButton.setOnAction(event -> onTutorial.accept(username));
        tutorialButton.setMaxWidth(Double.MAX_VALUE);
        tutorialButton.setStyle("""
                -fx-background-color: rgba(255,255,255,0.08);
                -fx-border-color: rgba(255,255,255,0.10);
                -fx-text-fill: #c8beb4;
                -fx-font-size: 18px;
                -fx-font-weight: 900;
                -fx-background-radius: 18;
                -fx-border-radius: 18;
                -fx-padding: 18 20 18 20;
                """);

        Button logoutButton = new Button("SIGN OUT");
        logoutButton.setOnAction(event -> {
            boolean confirm = AppDialogs.showConfirm(root.getScene().getWindow(), "Sign Out", "Return to the login screen?", "SIGN OUT", "CANCEL");
            if (confirm) {
                onLogout.run();
            }
        });
        logoutButton.setMaxWidth(Double.MAX_VALUE);
        logoutButton.setStyle("""
                -fx-background-color: rgba(112, 31, 12, 0.82);
                -fx-border-color: rgba(228, 89, 60, 0.42);
                -fx-text-fill: #ff5a47;
                -fx-font-size: 18px;
                -fx-font-weight: 900;
                -fx-background-radius: 18;
                -fx-border-radius: 18;
                -fx-padding: 18 20 18 20;
                """);

        HBox row = new HBox(18, tutorialButton, logoutButton);
        HBox.setHgrow(tutorialButton, Priority.ALWAYS);
        HBox.setHgrow(logoutButton, Priority.ALWAYS);
        return row;
    }

    /**
     * ITEM 1: Section header card now uses beige background (#F5F5DC) for
     * the header bar.  Dark text (#1a1a1a) ensures readable contrast on beige.
     * Hover effect: CSS -fx-background-color changes to BUTTON_HOVER_BEIGE.
     * FUTURE: To change the header style, edit headerCard.setStyle() below.
     */
    private VBox buildExpandableSection(String titleText,
                                        String subtitleText,
                                        String backgroundColor,
                                        String borderColor,
                                        javafx.scene.Node innerContent,
                                        boolean expandedInitially) {
        Label title = new Label(titleText);
        // ITEM 1: Dark text on beige for contrast
        title.setStyle("-fx-text-fill: #1a1a1a; -fx-font-size: 22px; -fx-font-weight: 900;");
        Label subtitle = new Label(subtitleText);
        subtitle.setStyle("-fx-text-fill: #4a3a28; -fx-font-size: 14px;");
        Label indicator = new Label(expandedInitially ? "−" : "+");
        indicator.setStyle("-fx-text-fill: #2a2a2a; -fx-font-size: 28px; -fx-font-weight: bold;");

        BorderPane header = new BorderPane();
        VBox text = new VBox(6, title, subtitle);
        header.setLeft(text);
        header.setRight(indicator);

        VBox headerCard = new VBox(header);
        headerCard.setPadding(new Insets(18, 22, 18, 22));
        // ITEM 1: Beige header background with rounded corners
        String beigeBg = BUTTON_BEIGE;
        headerCard.setStyle("""
                -fx-background-color: %s;
                -fx-border-color: rgba(180,160,120,0.55);
                -fx-background-radius: 18;
                -fx-border-radius: 18;
                -fx-cursor: hand;
                """.formatted(beigeBg));

        // ITEM 1: Hover effect — slightly darker beige
        headerCard.setOnMouseEntered(event ->
            headerCard.setStyle("""
                    -fx-background-color: %s;
                    -fx-border-color: rgba(180,160,120,0.55);
                    -fx-background-radius: 18;
                    -fx-border-radius: 18;
                    -fx-cursor: hand;
                    """.formatted(BUTTON_HOVER_BEIGE))
        );
        headerCard.setOnMouseExited(event ->
            headerCard.setStyle("""
                    -fx-background-color: %s;
                    -fx-border-color: rgba(180,160,120,0.55);
                    -fx-background-radius: 18;
                    -fx-border-radius: 18;
                    -fx-cursor: hand;
                    """.formatted(BUTTON_BEIGE))
        );

        VBox body = new VBox(innerContent);
        body.setPadding(new Insets(14, 0, 0, 0));
        body.setVisible(expandedInitially);
        body.setManaged(expandedInitially);

        headerCard.setOnMouseClicked(event -> {
            boolean next = !body.isVisible();
            body.setVisible(next);
            body.setManaged(next);
            indicator.setText(next ? "−" : "+");
        });

        return new VBox(headerCard, body);
    }

    private Button buildDifficultyRow(String title, String subtitle, String background, String accent, Runnable action) {
        Button button = new Button();
        button.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(button, Priority.ALWAYS);
        button.setOnAction(event -> action.run());

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-text-fill: " + accent + "; -fx-font-size: 28px; -fx-font-weight: 900;");
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.setStyle("-fx-text-fill: " + accent + "; -fx-font-size: 17px; -fx-font-weight: 700;");

        VBox text = new VBox(10, titleLabel, subtitleLabel);
        text.setAlignment(Pos.CENTER);

        button.setGraphic(text);
        button.setStyle("""
                -fx-background-color: %s;
                -fx-border-color: %s;
                -fx-background-radius: 18;
                -fx-border-radius: 18;
                -fx-padding: 28 40 28 40;
                """.formatted(background, accent));
        return button;
    }

    private Button buildActionCard(String title, String subtitle, String background, String accent, Runnable action) {
        Button button = new Button();
        button.setOnAction(event -> action.run());
        button.setMaxWidth(Double.MAX_VALUE);
        button.setPrefHeight(144);

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-text-fill: " + accent + "; -fx-font-size: 26px; -fx-font-weight: 900;");
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.setStyle("-fx-text-fill: " + accent + "; -fx-font-size: 15px; -fx-font-weight: 700;");

        VBox text = new VBox(8, titleLabel, subtitleLabel);
        text.setAlignment(Pos.CENTER);
        button.setGraphic(text);
        button.setStyle("""
                -fx-background-color: %s;
                -fx-border-color: %s;
                -fx-background-radius: 18;
                -fx-border-radius: 18;
                -fx-padding: 22 28 22 28;
                """.formatted(background, accent));
        HBox.setHgrow(button, Priority.ALWAYS);
        return button;
    }

    private Button buildThemeCard(String themeName) {
        ThemeManager.ThemePalette palette = paletteFor(themeName);
        Button button = new Button();
        button.setMaxWidth(Double.MAX_VALUE);
        // ITEM 4: Theme change is inline — no new window, no stage resize
        button.setOnAction(event -> {
            themeManager.setCurrentTheme(themeName);
            onRefreshHome.accept(username);
        });

        GridPane preview = new GridPane();
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                Rectangle square = new Rectangle(18, 18);
                square.setFill(Color.web(((row + col) % 2 == 0) ? palette.lightTile() : palette.darkTile()));
                preview.add(square, col, row);
            }
        }

        Circle p1 = new Circle(12, Color.web(palette.redPiece()));
        Circle p2 = new Circle(12, Color.web(palette.textPrimary()));
        HBox dots = new HBox(10, p1, p2);

        Label title = new Label(readableThemeName(themeName));
        title.setStyle("-fx-text-fill: #f4ede3; -fx-font-size: 20px; -fx-font-weight: 900;");

        VBox text = new VBox(10, title, dots);
        HBox box = new HBox(18, preview, text);
        box.setAlignment(Pos.CENTER_LEFT);

        String border = themeName.equalsIgnoreCase(themeManager.getCurrentTheme()) ? "#ffffff" : "rgba(255,255,255,0.18)";
        button.setGraphic(box);
        button.setStyle("""
                -fx-background-color: rgba(255,255,255,0.04);
                -fx-border-color: %s;
                -fx-background-radius: 18;
                -fx-border-radius: 18;
                -fx-padding: 18 22 18 22;
                """.formatted(border));
        return button;
    }

    private ThemeManager.ThemePalette paletteFor(String themeName) {
        String current = themeManager.getCurrentTheme();
        themeManager.setCurrentTheme(themeName);
        ThemeManager.ThemePalette palette = themeManager.getPalette();
        themeManager.setCurrentTheme(current);
        return palette;
    }

    private String readableThemeName(String themeName) {
        return "Default".equalsIgnoreCase(themeName) ? "Classic" : themeName;
    }

    private void startGame(GameMode mode) {
        onStartGame.accept(new GameConfig(username, mode, themeManager.getCurrentTheme(), "", 55555, null, null));
    }

    private void hostOnlineGame() {
        onShowHostGame.accept(username);
    }

    private void joinOnlineGame() {
        onShowJoinGame.accept(username);
    }

    private void refreshUserLabel() {
        userLabel.setText(username + "  (edit)");
    }

    private void renameUser() {
        AppDialogs.showTextInput(
                root.getScene().getWindow(),
                "Rename Account",
                "NEW USERNAME",
                "Enter your new username",
                this.username,
                "SAVE"
        ).ifPresent(newName -> {
            try {
                if (accountManager.renameUser(this.username, newName)) {
                    this.username = newName.trim();
                    refreshUserLabel();
                } else {
                    showMessage("Rename failed", "That username is already in use or the account no longer exists.");
                }
            } catch (IllegalArgumentException exception) {
                showMessage("Rename failed", exception.getMessage());
            }
        });
    }

    private void showMessage(String title, String message) {
        AppDialogs.showInfo(root.getScene().getWindow(), title, message, "OK");
    }

    private ImageView createBackgroundImage(Image image) {
        ImageView background = new ImageView(image);
        background.setPreserveRatio(false);
        background.fitWidthProperty().bind(root.widthProperty());
        background.fitHeightProperty().bind(root.heightProperty());
        return background;
    }

    private Button buildMusicToggle() {
        Button button = new Button(audioManager.isMusicEnabled() ? "Music: On" : "Music: Off");
        button.setOnAction(event -> {
            audioManager.toggleMusic();
            button.setText(audioManager.isMusicEnabled() ? "Music: On" : "Music: Off");
        });
        button.setStyle("""
                -fx-background-color: rgba(255,255,255,0.08);
                -fx-text-fill: #d8c0a0;
                -fx-font-size: 13px;
                -fx-font-weight: 900;
                -fx-background-radius: 12;
                """);
        return button;
    }
}
