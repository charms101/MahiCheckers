package checkers.ui;

import checkers.audio.AudioManager;
import checkers.game.GameMode;
import checkers.model.GameConfig;
import checkers.network.Client;
import checkers.network.RoomCodeService;
import checkers.theme.ThemeManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.util.function.Consumer;

public class JoinGameUI {
    private final StackPane root = new StackPane();

    public JoinGameUI(String username,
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

        BorderPane content = new BorderPane();
        content.setPadding(new Insets(24));
        content.setTop(topBar(audioManager, onBack));

        Label title = new Label("Join a Game");
        title.setStyle("-fx-text-fill: #f3debe; -fx-font-size: 40px; -fx-font-weight: 900;");

        TextField roomCodeField = new TextField();
        roomCodeField.setPromptText("Enter room code...");
        roomCodeField.textProperty().addListener((obs, oldValue, newValue) -> {
            String cleaned = newValue.toUpperCase().replaceAll("[^A-Z0-9]", "");
            if (!cleaned.equals(newValue)) {
                roomCodeField.setText(cleaned);
            }
        });
        roomCodeField.setStyle("""
                -fx-background-color: rgba(61, 35, 20, 0.94);
                -fx-text-fill: #b79d82;
                -fx-prompt-text-fill: #8f7b68;
                -fx-background-radius: 22;
                -fx-border-radius: 22;
                -fx-border-color: rgba(163, 122, 80, 0.32);
                -fx-padding: 18 24 18 24;
                -fx-font-size: 28px;
                -fx-font-weight: bold;
                """);
        roomCodeField.setMaxWidth(540);

        Label feedback = new Label(" ");
        feedback.setStyle("-fx-text-fill: #af9070; -fx-font-size: 15px;");

        Button join = new Button("JOIN GAME");
        join.setStyle("""
                -fx-background-color: linear-gradient(to bottom, #b58863, #9b7452);
                -fx-text-fill: white;
                -fx-font-size: 22px;
                -fx-font-weight: 900;
                -fx-background-radius: 22;
                -fx-padding: 20 26 20 26;
                """);
        join.setMinWidth(540);
        join.setOnAction(event -> {
            feedback.setText("Looking for room...");
            RoomCodeService.HostResolution resolution = RoomCodeService.resolve(roomCodeField.getText().trim(), 2000);
            if (resolution == null) {
                feedback.setText("Could not find that room on your local network.");
                return;
            }
            try {
                Client client = new Client(resolution.host(), resolution.port());
                onStartGame.accept(new GameConfig(username, GameMode.ONLINE_CLIENT, themeManager.getCurrentTheme(), resolution.host(), resolution.port(), client, roomCodeField.getText().trim()));
            } catch (IOException exception) {
                feedback.setText("Unable to join room.");
            }
        });

        VBox center = new VBox(22, title, roomCodeField, join, feedback);
        center.setAlignment(Pos.CENTER_LEFT);
        center.setMaxWidth(700);
        center.setPadding(new Insets(40, 80, 40, 80));
        content.setCenter(center);
        root.getChildren().add(content);
    }

    public Parent getView() {
        return root;
    }

    private BorderPane topBar(AudioManager audioManager, Runnable onBack) {
        BorderPane bar = new BorderPane();
        bar.setPadding(new Insets(8, 8, 12, 8));
        Label title = new Label("ONLINE PLAY");
        title.setStyle("-fx-text-fill: #a89278; -fx-font-size: 18px; -fx-font-weight: bold;");

        Button back = new Button("Back");
        back.setOnAction(event -> onBack.run());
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
}
