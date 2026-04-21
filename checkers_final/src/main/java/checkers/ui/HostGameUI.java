package checkers.ui;

// =============================================================================
// HostGameUI.java
// FIX 1 (wrong order — code shown after error):
//   The original code showed an "Unable to host" error BEFORE displaying the room
//   code. This happened because Server() was constructed inside the constructor,
//   immediately throwing an IOException before the UI was built.
//   Fix: Build the entire UI first, then start the server on the next JavaFX
//   pulse via Platform.runLater(). The room code is always visible before any
//   error can appear.
//
// FIX 2 (minimize on error dialog):
//   root.getScene() was null when the IOException fired (the node hadn't been
//   added to a live scene yet), so the dialog had no owner → the main window
//   lost focus and dropped behind on macOS/Windows.
//   Fix: Defer server startup to Platform.runLater(), by which time the scene
//   swap in Main has completed and root.getScene().getWindow() is valid.
//
// FIX 3 (port already in use):
//   If port 55555 is already in use (e.g. previous session didn't clean up),
//   we now try a small range of fallback ports before giving up.
// =============================================================================

import checkers.audio.AudioManager;
import checkers.game.GameMode;
import checkers.model.GameConfig;
import checkers.network.RoomCodeService;
import checkers.network.Server;
import checkers.theme.ThemeManager;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.Closeable;
import java.io.IOException;
import java.util.function.Consumer;

public class HostGameUI {
    private final StackPane root = new StackPane();
    private Server server;
    private Closeable advertiser;

    // Base port — if occupied, tries BASE_PORT+1 … BASE_PORT+FALLBACK_RANGE
    private static final int BASE_PORT      = 55555;
    private static final int FALLBACK_RANGE = 10;

    public HostGameUI(String username,
                      ThemeManager themeManager,
                      AudioManager audioManager,
                      Consumer<GameConfig> onStartGame,
                      Runnable onBack) {

        root.setStyle("-fx-background-color: linear-gradient(to bottom right, #1a0a00 0%, #2d1b0e 60%, #1a0000 100%);");
        if (themeManager.getAssets().menuBackground() != null) {
            ImageView background = new ImageView(themeManager.getAssets().menuBackground());
            background.setPreserveRatio(false);
            background.fitWidthProperty().bind(root.widthProperty());
            background.fitHeightProperty().bind(root.heightProperty());
            root.getChildren().add(background);
        }

        // FIX 1: Build full UI (including room code label) BEFORE starting server.
        // Previously the server was started here, which meant an IOException would
        // fire before the UI was ever added to the scene.
        String roomCode = RoomCodeService.generateCode();

        Label title = new Label("Waiting for Opponent");
        title.setStyle("-fx-text-fill: #f3debe; -fx-font-size: 40px; -fx-font-weight: 900;");
        Label subtitle = new Label("Share this code with your opponent:");
        subtitle.setStyle("-fx-text-fill: #af9070; -fx-font-size: 18px;");

        Label codeLabel = new Label(roomCode);
        codeLabel.setStyle("""
                -fx-text-fill: #f6deb3;
                -fx-font-size: 84px;
                -fx-font-weight: 900;
                -fx-letter-spacing: 6px;
                -fx-background-color: rgba(61, 35, 20, 0.94);
                -fx-background-radius: 28;
                -fx-border-color: rgba(163, 122, 80, 0.32);
                -fx-border-radius: 28;
                -fx-padding: 26 60 26 60;
                """);

        Label statusLabel = new Label("Starting server...");
        statusLabel.setStyle("-fx-text-fill: #8c735b; -fx-font-size: 18px; -fx-font-weight: bold;");

        VBox center = new VBox(28, title, subtitle, codeLabel, statusLabel);
        center.setAlignment(Pos.CENTER);

        BorderPane content = new BorderPane();
        content.setPadding(new Insets(24));
        content.setTop(topBar(audioManager, onBack));
        content.setCenter(center);
        root.getChildren().add(content);

        // FIX 2: Defer server startup to the next JavaFX pulse.
        // By the time Platform.runLater fires, Main.swapScene() has completed,
        // so root.getScene().getWindow() is a valid non-null Stage reference.
        // This ensures any error dialog has a proper owner and won't cause the
        // main window to lose focus or exit fullscreen.
        Platform.runLater(() -> startServer(username, themeManager, onStartGame, onBack, roomCode, statusLabel));
    }

    public Parent getView() {
        return root;
    }

    /**
     * FIX 3: Try BASE_PORT first, then fall back to BASE_PORT+1 … +FALLBACK_RANGE
     * to handle "address already in use" from a previous session.
     * Updates statusLabel with "WAITING FOR PLAYER 2..." once the server is bound.
     */
    private void startServer(String username,
                              ThemeManager themeManager,
                              Consumer<GameConfig> onStartGame,
                              Runnable onBack,
                              String roomCode,
                              Label statusLabel) {
        int boundPort = -1;

        for (int offset = 0; offset <= FALLBACK_RANGE; offset++) {
            int port = BASE_PORT + offset;
            try {
                server = new Server(port);
                boundPort = port;
                break; // Successfully bound
            } catch (IOException e) {
                server = null;
                if (offset == FALLBACK_RANGE) {
                    // All ports exhausted — show error with valid owner now that scene is live
                    AppDialogs.showInfo(
                            root.getScene().getWindow(),
                            "Host Game",
                            "Unable to host game: port " + BASE_PORT + "–" + (BASE_PORT + FALLBACK_RANGE)
                                    + " are all in use.\n\nTry again in a few seconds.",
                            "OK"
                    );
                    onBack.run();
                    return;
                }
            }
        }

        final int finalPort = boundPort;
        statusLabel.setText("WAITING FOR PLAYER 2...");

        try {
            advertiser = RoomCodeService.advertise(roomCode, finalPort);
        } catch (IOException e) {
            // Advertising failure is non-fatal — LAN discovery won't work but
            // direct IP connection still will. Just update the status.
            statusLabel.setText("WAITING... (LAN discovery unavailable)");
        }

        server.setOnConnected(() -> Platform.runLater(() -> {
            closeAdvertiser();
            onStartGame.accept(new GameConfig(
                    username, GameMode.ONLINE_HOST,
                    themeManager.getCurrentTheme(),
                    "", finalPort, server, roomCode
            ));
        }));
    }

    private BorderPane topBar(AudioManager audioManager, Runnable onBack) {
        BorderPane bar = new BorderPane();
        bar.setPadding(new Insets(8, 8, 12, 8));

        Label title = new Label("ONLINE PLAY");
        title.setStyle("-fx-text-fill: #a89278; -fx-font-size: 18px; -fx-font-weight: bold;");

        Button back = new Button("Back");
        back.setOnAction(event -> {
            closeAdvertiser();
            if (server != null) {
                server.close();
            }
            onBack.run();
        });
        back.setStyle("-fx-background-color: transparent; -fx-text-fill: #d9c2a1; -fx-font-weight: bold;");

        Button music = new Button(audioManager.isMusicEnabled() ? "Music: On" : "Music: Off");
        music.setOnAction(event -> {
            audioManager.toggleMusic();
            music.setText(audioManager.isMusicEnabled() ? "Music: On" : "Music: Off");
        });
        music.setStyle("-fx-background-color: rgba(255,255,255,0.08); -fx-text-fill: #d8c0a0; -fx-font-weight: bold; -fx-background-radius: 12;");

        Region spacer = new Region();
        BorderPane.setAlignment(title, Pos.CENTER);
        bar.setLeft(back);
        bar.setCenter(title);
        bar.setRight(music);
        return bar;
    }

    private void closeAdvertiser() {
        if (advertiser != null) {
            try {
                advertiser.close();
            } catch (IOException ignored) {
            }
            advertiser = null;
        }
    }
}
