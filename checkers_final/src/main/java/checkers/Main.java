package checkers;

import checkers.auth.AccountManager;
import checkers.audio.AudioManager;
import checkers.auth.LoginUI;
import checkers.menu.HomePageUI;
import checkers.model.GameConfig;
import checkers.model.WinnerInfo;
import checkers.theme.ThemeManager;
import checkers.ui.GameUI;
import checkers.ui.HostGameUI;
import checkers.ui.JoinGameUI;
import checkers.ui.TutorialUI;
import checkers.ui.WinnerUI;
import javafx.animation.FadeTransition;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;

public class Main extends Application {
    private Stage stage;
    private AccountManager accountManager;
    private ThemeManager themeManager;
    private AudioManager audioManager;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        this.accountManager = new AccountManager();
        this.themeManager = new ThemeManager();
        this.audioManager = new AudioManager();
        audioManager.startBackgroundMusic();

        stage.setTitle("Pixel Checkers");
        stage.setMinWidth(1100);
        stage.setMinHeight(760);

        showLogin();
        stage.show();
    }

    private void showLogin() {
        LoginUI loginUI = new LoginUI(accountManager, themeManager, audioManager, this::showHome);
        swapScene(loginUI.getView(), 980, 700);
    }

    private void showHome(String username) {
        HomePageUI homePageUI = new HomePageUI(
                username,
                accountManager,
                themeManager,
                audioManager,
                this::showGame,
                this::showHostGame,
                this::showJoinGame,
                this::showTutorial,
                this::showLogin,
                this::showHome
        );
        swapScene(homePageUI.getView(), 1180, 820);
    }

    private void showTutorial(String username) {
        TutorialUI tutorialUI = new TutorialUI(
                themeManager,
                audioManager,
                () -> showHome(username)
        );
        swapScene(tutorialUI.getView(), 980, 720);
    }

    private void showHostGame(String username) {
        HostGameUI hostGameUI = new HostGameUI(
                username,
                themeManager,
                audioManager,
                this::showGame,
                () -> showHome(username)
        );
        swapScene(hostGameUI.getView(), 1180, 820);
    }

    private void showJoinGame(String username) {
        JoinGameUI joinGameUI = new JoinGameUI(
                username,
                themeManager,
                audioManager,
                this::showGame,
                () -> showHome(username)
        );
        swapScene(joinGameUI.getView(), 1180, 820);
    }

    private void showGame(GameConfig config) {
        GameUI gameUI = new GameUI(
                config,
                themeManager,
                audioManager,
                () -> showHome(config.username()),
                this::showWinner
        );
        swapScene(gameUI.getView(), 1280, 860);
    }

    private void showWinner(WinnerInfo winnerInfo) {
        WinnerUI winnerUI = new WinnerUI(
                winnerInfo,
                themeManager,
                audioManager,
                () -> showHome(winnerInfo.username())
        );
        swapScene(winnerUI.getView(), 980, 720);
    }

    /**
     * Reuses the same Scene across all screens (only swaps the root node).
     * This avoids calling stage.setScene() which exits fullscreen on macOS.
     * Window is only resized when not in fullscreen mode.
     */
    private void swapScene(Parent root, double width, double height) {
        if (stage.getScene() == null) {
            stage.setScene(new Scene(root, width, height));
        } else {
            stage.getScene().setRoot(root);
            if (!stage.isFullScreen()) {
                stage.setWidth(width);
                stage.setHeight(height);
            }
        }
        FadeTransition fade = new FadeTransition(Duration.millis(280), root);
        fade.setFromValue(0.55);
        fade.setToValue(1.0);
        fade.play();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
