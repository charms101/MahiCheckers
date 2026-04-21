package checkers.ui;

// =============================================================================
// AppDialogs.java  —  OVERLAY-BASED DIALOGS (no child Stage)
//
// ROOT CAUSE of the fullscreen/minimize glitch:
//   Every previous attempt created a child Stage (even TRANSPARENT/UNDECORATED).
//   On macOS and Windows the OS tracks child windows owned by a fullscreen Stage
//   and triggers a fullscreen-exit animation when that child closes.  No recovery
//   code fixes this — the animation fires at the OS level before Java runs.
//
// THE FIX:
//   Never create a second Stage.  Inject a dim overlay StackPane directly onto
//   the existing scene root, then spin a tight sleep loop on the FX thread to
//   block the caller while keeping the UI alive (JavaFX processes input/repaints
//   on a separate render thread, so sleeping here does NOT freeze the screen).
//   When a button sets closed=true the loop exits, the overlay is removed, and
//   the caller resumes — all inside the same Stage, zero OS window events.
// =============================================================================

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public final class AppDialogs {

    private AppDialogs() {}

    // ── Public API ────────────────────────────────────────────────────────────

    public static void showInfo(Window owner, String title, String message, String buttonText) {
        AtomicBoolean closed = new AtomicBoolean(false);
        runOverlay(owner, title, buildMessageContent(message, buttonText, closed), closed);
    }

    public static boolean showConfirm(Window owner, String title, String message,
                                       String confirmText, String cancelText) {
        AtomicBoolean closed    = new AtomicBoolean(false);
        AtomicBoolean confirmed = new AtomicBoolean(false);
        runOverlay(owner, title, buildConfirmContent(message, confirmText, cancelText, confirmed, closed), closed);
        return confirmed.get();
    }

    public static Optional<String> showTextInput(Window owner, String title,
                                                  String labelText, String promptText,
                                                  String defaultValue, String confirmText) {
        AtomicBoolean          closed = new AtomicBoolean(false);
        AtomicReference<String> result = new AtomicReference<>(null);
        runOverlay(owner, title, buildInputContent(labelText, promptText, defaultValue, confirmText, result, closed), closed);
        return Optional.ofNullable(result.get()).map(String::trim).filter(s -> !s.isEmpty());
    }

    // ── Core overlay ──────────────────────────────────────────────────────────

    private static void runOverlay(Window owner, String title, VBox content, AtomicBoolean closed) {
        Pane rootPane = getRootPane(owner);

        // Full-size dim layer
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.58);");
        overlay.prefWidthProperty().bind(rootPane.widthProperty());
        overlay.prefHeightProperty().bind(rootPane.heightProperty());

        // Dialog card
        Label titleLabel = new Label(title.toUpperCase());
        titleLabel.setStyle("-fx-text-fill: #f8f1e4; -fx-font-size: 26px; -fx-font-weight: 900;");

        VBox card = new VBox(18, titleLabel, content);
        card.setMaxWidth(480);
        card.setPadding(new Insets(28));
        card.setStyle("""
                -fx-background-color: rgba(20, 10, 0, 0.97);
                -fx-background-radius: 20;
                -fx-border-color: rgba(202, 161, 119, 0.40);
                -fx-border-radius: 20;
                -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.65), 28, 0.4, 0, 8);
                """);

        overlay.getChildren().add(card);
        StackPane.setAlignment(card, Pos.CENTER);
        rootPane.getChildren().add(overlay);

        // Spin until a button sets closed=true.
        // JavaFX renders on its own Prism thread — sleeping the FX application
        // thread does NOT freeze the display or block button clicks.
        while (!closed.get()) {
            try {
                Thread.sleep(8);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        rootPane.getChildren().remove(overlay);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static Pane getRootPane(Window owner) {
        Node root = owner.getScene().getRoot();
        if (root instanceof Pane p) return p;
        StackPane wrapper = new StackPane(root);
        owner.getScene().setRoot(wrapper);
        return wrapper;
    }

    private static VBox buildMessageContent(String message, String buttonText, AtomicBoolean closed) {
        Label body = new Label(message);
        body.setWrapText(true);
        body.setStyle("-fx-text-fill: #d7c0a1; -fx-font-size: 16px;");
        Button ok = buildPrimaryButton(buttonText);
        ok.setOnAction(e -> closed.set(true));
        VBox box = new VBox(22, body, ok);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private static VBox buildConfirmContent(String message, String confirmText, String cancelText,
                                             AtomicBoolean confirmed, AtomicBoolean closed) {
        Label body = new Label(message);
        body.setWrapText(true);
        body.setStyle("-fx-text-fill: #d7c0a1; -fx-font-size: 16px;");

        Button cancel = buildSecondaryButton(cancelText);
        cancel.setOnAction(e -> closed.set(true));

        Button confirm = buildPrimaryButton(confirmText);
        confirm.setOnAction(e -> { confirmed.set(true); closed.set(true); });

        HBox buttons = new HBox(12, cancel, confirm);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        VBox box = new VBox(22, body, buttons);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private static VBox buildInputContent(String labelText, String promptText,
                                           String defaultValue, String confirmText,
                                           AtomicReference<String> result, AtomicBoolean closed) {
        Label label = new Label(labelText);
        label.setStyle("-fx-text-fill: #b89a76; -fx-font-size: 12px; -fx-font-weight: bold;");

        TextField input = new TextField(defaultValue);
        input.setPromptText(promptText);
        input.setStyle("""
                -fx-background-color: rgba(255,255,255,0.05);
                -fx-text-fill: #efe4d2;
                -fx-prompt-text-fill: #8f7b68;
                -fx-background-radius: 10;
                -fx-border-radius: 10;
                -fx-border-color: rgba(181,136,99,0.26);
                -fx-padding: 14 16 14 16;
                -fx-font-size: 16px;
                """);

        Button cancel = buildSecondaryButton("CANCEL");
        cancel.setOnAction(e -> closed.set(true));

        Button confirm = buildPrimaryButton(confirmText);
        confirm.setOnAction(e -> { result.set(input.getText()); closed.set(true); });

        HBox buttons = new HBox(12, cancel, confirm);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        VBox box = new VBox(12, label, input, buttons);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private static Button buildPrimaryButton(String text) {
        Button b = new Button(text);
        b.setStyle("""
                -fx-background-color: linear-gradient(to bottom, #b58863, #9b7452);
                -fx-text-fill: #1b120d;
                -fx-font-size: 16px;
                -fx-font-weight: 900;
                -fx-background-radius: 10;
                -fx-padding: 12 22 12 22;
                """);
        return b;
    }

    private static Button buildSecondaryButton(String text) {
        Button b = new Button(text);
        b.setStyle("""
                -fx-background-color: rgba(255,255,255,0.07);
                -fx-text-fill: #d5bf9f;
                -fx-font-size: 16px;
                -fx-font-weight: 900;
                -fx-background-radius: 10;
                -fx-border-color: rgba(202, 161, 119, 0.18);
                -fx-border-radius: 10;
                -fx-padding: 12 22 12 22;
                """);
        return b;
    }
}
