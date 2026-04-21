package checkers.ui;

// =============================================================================
// TutorialUI.java
// CHANGES:
//   1. ITEM 9:  Background now uses loginBackground (same as login page) for
//               visual consistency across the app.
//   2. ITEM 5:  Content is wrapped in a ScrollPane for full scrollability.
//   3. ITEM 9:  Semi-transparent card panel over background for readability.
// WHY:  Requirement 9 says How-to-Play must use the login page background
//       and remain scrollable and readable.
// FUTURE: Expand the rules text here — no layout changes needed.
// =============================================================================

import checkers.audio.AudioManager;
import checkers.theme.ThemeManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class TutorialUI {
    private final StackPane root = new StackPane();

    public TutorialUI(ThemeManager themeManager, AudioManager audioManager, Runnable onBack) {
        ThemeManager.ThemePalette palette = themeManager.getPalette();
        ThemeManager.ThemeAssets assets = themeManager.getAssets();

        // ITEM 9 + ITEM 6: Use loginBackground for consistency with login screen
        root.setStyle("-fx-background-color: " + palette.background() + ";");
        Image bg = assets.loginBackground() != null ? assets.loginBackground()
                 : assets.tutorialBackground() != null ? assets.tutorialBackground()
                 : assets.menuBackground();
        if (bg != null) {
            ImageView background = new ImageView(bg);
            background.setPreserveRatio(false);
            background.fitWidthProperty().bind(root.widthProperty());
            background.fitHeightProperty().bind(root.heightProperty());
            root.getChildren().add(background);
        }

        // ITEM 9: Semi-transparent card panel so text is readable over background
        VBox card = new VBox(20);
        card.setPadding(new Insets(32));
        card.setMaxWidth(720);
        card.setStyle("""
                -fx-background-color: rgba(16, 8, 2, 0.82);
                -fx-background-radius: 20;
                -fx-border-color: rgba(202, 161, 119, 0.24);
                -fx-border-radius: 20;
                """);

        // Top bar with music toggle
        card.getChildren().add(buildTopBar(audioManager));

        Label title = new Label("How to Play Checkers");
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #f3debe;");
        card.getChildren().add(title);

        // Rules text — styled for dark background
        TextArea tutorial = new TextArea("""
                Rules of Checkers

                1. Pieces move diagonally on dark squares only.
                2. Regular pieces move one tile forward per turn.
                3. If a capture is available, you must take it.
                4. A piece can continue capturing in the same turn through multiple jumps.
                5. Reaching the opposite edge promotes a piece into a king.
                6. Kings move diagonally forward and backward.
                7. You win by capturing every opposing piece or leaving the opponent with no legal moves.

                Tips

                - Highlighted tiles show the currently legal destinations.
                - In solo mode, Red is controlled by the human player and Black is controlled by the AI.
                - In online mode, the host plays Red and the joining player controls Black.
                - Easy AI makes random moves; Medium AI prefers captures and promotions; Hard AI uses Minimax with depth 5.
                """);
        tutorial.setEditable(false);
        tutorial.setWrapText(true);
        tutorial.setPrefRowCount(14);
        tutorial.setStyle("""
                -fx-control-inner-background: rgba(30, 15, 5, 0.70);
                -fx-text-fill: #e8d5bc;
                -fx-font-size: 15px;
                -fx-border-color: rgba(181, 136, 99, 0.26);
                -fx-border-radius: 10;
                -fx-background-radius: 10;
                """);
        card.getChildren().add(tutorial);

        Button backButton = new Button("Back to Menu");
        backButton.setStyle("""
                -fx-background-color: linear-gradient(to bottom, #b58863, #9b7452);
                -fx-text-fill: white;
                -fx-font-size: 15px;
                -fx-font-weight: bold;
                -fx-background-radius: 14;
                -fx-padding: 12 24 12 24;
                """);
        backButton.setOnAction(event -> onBack.run());
        card.getChildren().add(backButton);

        // ITEM 5: Wrap in ScrollPane so rules text is scrollable on small screens
        ScrollPane scrollPane = new ScrollPane(card);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setStyle("""
                -fx-background: transparent;
                -fx-background-color: transparent;
                -fx-border-color: transparent;
                """);

        StackPane.setAlignment(scrollPane, Pos.CENTER);
        scrollPane.setPadding(new Insets(30));
        root.getChildren().add(scrollPane);
    }

    private HBox buildTopBar(AudioManager audioManager) {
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
                -fx-font-weight: bold;
                -fx-background-radius: 12;
                """);
        HBox bar = new HBox(spacer, musicToggle);
        bar.setAlignment(Pos.CENTER_RIGHT);
        return bar;
    }

    public Parent getView() {
        return root;
    }
}
