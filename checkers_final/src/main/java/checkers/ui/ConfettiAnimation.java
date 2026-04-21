package checkers.ui;

// =============================================================================
// ConfettiAnimation.java
// WHAT:  Self-contained confetti particle animation that overlays any StackPane.
//        Extracted from WinnerUI into its own class for reusability (Item 11).
// WHY:   Item 11 requires separation of concerns — animation logic should not
//        live inside UI screens.
// ITEM 7: This implements the "winner celebration" confetti animation.
//         Non-blocking: runs on a JavaFX Timeline, never freezes the UI thread.
// USAGE:
//   StackPane overlay = new StackPane();
//   ConfettiAnimation anim = new ConfettiAnimation(overlay);
//   anim.start();
//   // later:
//   anim.stop();
// FUTURE: Pass a duration to auto-stop after N seconds. Adjust PARTICLE_COUNT
//         and FALL_SPEED_MIN/MAX constants for density and speed tuning.
// =============================================================================

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.Random;

public class ConfettiAnimation {

    // Tune these constants to change confetti density and speed.
    private static final int    PARTICLE_COUNT  = 80;
    private static final double FALL_SPEED_MIN  = 4.0;
    private static final double FALL_SPEED_MAX  = 10.0;
    private static final double VIEWPORT_HEIGHT = 500.0;
    private static final double VIEWPORT_WIDTH  = 1100.0;

    private final StackPane layer;
    private Timeline timeline;

    /**
     * @param layer The StackPane to place confetti particles into.
     *              Typically a transparent overlay pane that sits above game content.
     */
    public ConfettiAnimation(StackPane layer) {
        this.layer = layer;
    }

    /**
     * Start the confetti animation.
     * Creates particles and begins the fall loop.
     * Safe to call multiple times — will not create duplicate particles.
     */
    public void start() {
        if (timeline != null && timeline.getStatus() == Animation.Status.RUNNING) {
            return; // Already running
        }
        layer.getChildren().clear();
        spawnParticles();
        timeline = new Timeline(new KeyFrame(Duration.millis(16), event -> tick()));
        timeline.setCycleCount(Animation.INDEFINITE);
        timeline.play();
    }

    /**
     * Stop the animation and clear all particles from the layer.
     */
    public void stop() {
        if (timeline != null) {
            timeline.stop();
        }
        layer.getChildren().clear();
    }

    // -------------------------------------------------------------------------
    // Internals
    // -------------------------------------------------------------------------

    private void spawnParticles() {
        Random random = new Random();
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            double w = 6 + random.nextDouble() * 6;
            double h = 12 + random.nextDouble() * 10;
            Rectangle confetti = new Rectangle(w, h,
                    Color.hsb(random.nextDouble() * 360, 0.85, 1.0, 0.9));
            // Spread across the viewport width, start above the visible area
            confetti.setTranslateX(random.nextDouble() * VIEWPORT_WIDTH - VIEWPORT_WIDTH / 2.0);
            confetti.setTranslateY(-250 - random.nextDouble() * 350);
            confetti.setRotate(random.nextDouble() * 180);
            // Store per-particle fall speed in UserData
            confetti.setUserData(FALL_SPEED_MIN + random.nextDouble() * (FALL_SPEED_MAX - FALL_SPEED_MIN));
            layer.getChildren().add(confetti);
        }
    }

    /**
     * Called every ~16 ms (≈60 fps) to advance all particles downward.
     * Particles that exit the bottom are recycled to the top.
     */
    private void tick() {
        Random random = new Random();
        for (javafx.scene.Node node : layer.getChildren()) {
            double speed = node.getUserData() instanceof Double d ? d : 5.0;
            node.setTranslateY(node.getTranslateY() + speed);
            node.setRotate(node.getRotate() + 3.5);
            if (node.getTranslateY() > VIEWPORT_HEIGHT) {
                // Recycle: reset to just above top with slight random x drift
                node.setTranslateX(node.getTranslateX() + (random.nextDouble() - 0.5) * 40);
                node.setTranslateY(-150 - random.nextDouble() * 100);
            }
        }
    }
}
