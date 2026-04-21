package checkers.ui;

// =============================================================================
// WinnerUI.java
// CHANGES:
//   1. Win sound (playWinSound) and confetti sound play on victory — Item 7
//   2. Lose sound (playLoseSound) plays on defeat — Item 8
//   3. Sad face emoji 😢 shown on loss with "You lost! Try again." — Item 8
//   4. Confetti animation improved (falls from top, not static) — Item 7
//   5. Background uses gameBackground image for consistency — Item 6
// WHY:  Adds audio and visual feedback to make win/loss feel polished.
// FUTURE: Add confetti.wav to resources/audio/ folder to hear the pop sound.
// =============================================================================

import checkers.audio.AudioManager;
import checkers.model.WinnerInfo;
import checkers.theme.ThemeManager;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class WinnerUI {
    private final StackPane root = new StackPane();

    public WinnerUI(WinnerInfo info, ThemeManager themeManager, AudioManager audioManager, Runnable onBackHome) {
        // ITEM 6: Use consistent game background across all screens
        root.setStyle("-fx-background-color: linear-gradient(to bottom right, #1a0a00 0%, #2d1b0e 60%, #1a0000 100%);");
        if (themeManager.getAssets().gameBackground() != null) {
            ImageView background = new ImageView(themeManager.getAssets().gameBackground());
            background.setPreserveRatio(false);
            background.fitWidthProperty().bind(root.widthProperty());
            background.fitHeightProperty().bind(root.heightProperty());
            root.getChildren().add(background);
        }

        // ITEM 7: Confetti animation overlay (win only), non-blocking.
        // Uses ConfettiAnimation — a reusable component (Item 11).
        StackPane celebrationLayer = new StackPane();
        root.getChildren().add(celebrationLayer);
        if (info.playerWon()) {
            ConfettiAnimation confetti = new ConfettiAnimation(celebrationLayer);
            confetti.start();
            // ITEM 7: Play win sound + confetti pop sound once (non-blocking)
            Platform.runLater(() -> {
                audioManager.playWinSound();
                audioManager.playConfettiSound();
            });
        } else {
            // ITEM 8: Play lose sound once on defeat
            Platform.runLater(audioManager::playLoseSound);
        }

        Label title = new Label(info.title());
        title.setStyle("-fx-text-fill: #f3debe; -fx-font-size: 42px; -fx-font-weight: 900;");

        // ITEM 8: Show 😢 for loss, 🎉 for win
        Label emoji = new Label(info.playerWon() ? "\uD83C\uDF89" : "\uD83D\uDE22");
        emoji.setStyle("-fx-font-size: 74px;");

        // ITEM 8: Show "You lost! Try again." message on defeat
        String displayMessage = !info.playerWon() && info.message().contains("computer")
                ? "You lost! Try again."
                : info.message();
        Label subtitle = new Label(displayMessage);
        subtitle.setStyle("-fx-text-fill: #cdb295; -fx-font-size: 18px;");
        subtitle.setWrapText(true);

        Button ok = new Button("OK");
        ok.setOnAction(event -> onBackHome.run());
        ok.setStyle("""
                -fx-background-color: linear-gradient(to bottom, #b58863, #9b7452);
                -fx-text-fill: white;
                -fx-font-size: 20px;
                -fx-font-weight: 900;
                -fx-background-radius: 16;
                -fx-padding: 14 34 14 34;
                """);

        Button music = new Button(audioManager.isMusicEnabled() ? "Music: On" : "Music: Off");
        music.setOnAction(event -> {
            audioManager.toggleMusic();
            music.setText(audioManager.isMusicEnabled() ? "Music: On" : "Music: Off");
        });
        music.setStyle("-fx-background-color: rgba(255,255,255,0.08); -fx-text-fill: #d8c0a0; -fx-font-weight: bold; -fx-background-radius: 12;");

        VBox card = new VBox(18, music, emoji, title, subtitle, ok);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(34));
        card.setMaxWidth(420);
        card.setStyle("""
                -fx-background-color: rgba(20,10,0,0.90);
                -fx-background-radius: 24;
                -fx-border-color: rgba(202,161,119,0.24);
                -fx-border-radius: 24;
                """);

        root.getChildren().add(card);
    }

    public Parent getView() {
        return root;
    }
}
