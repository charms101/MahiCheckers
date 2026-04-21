package checkers.audio;

// =============================================================================
// MusicManager.java
// WHAT:  Loads and plays audio files from src/main/resources/audio/.
//        Supports background music (looping) and one-shot sound effects.
// WHY:   Separates audio file management from AudioManager's synth logic,
//        allowing developers to swap music simply by replacing .wav files.
// HOW TO CHANGE MUSIC (Developer):
//   1. Replace the file in src/main/resources/audio/ (keep the same filename)
//   2. Rebuild — no code changes needed.
// =============================================================================

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;

public class MusicManager {

    // -------------------------------------------------------------------------
    // Audio file names loaded from /resources/audio/
    // To change a sound, replace the file and keep the same name below.
    // -------------------------------------------------------------------------
    private static final String BG_MUSIC     = "/audio/bg_music.wav";
    private static final String WIN_SOUND    = "/audio/win_sound.wav";
    private static final String LOSE_SOUND   = "/audio/lose_sound.wav";
    private static final String CONFETTI_SFX = "/audio/confetti.wav";

    private Clip backgroundClip;

    // -------------------------------------------------------------------------
    // Background music — loads from resources, loops indefinitely across
    // all screens. Call once on app start; does not restart if already playing.
    // -------------------------------------------------------------------------
    public void startBackgroundMusic() {
        if (backgroundClip != null && backgroundClip.isRunning()) {
            return; // Already playing — do NOT restart (requirement: no restart on navigation)
        }
        try {
            if (backgroundClip == null) {
                backgroundClip = loadClip(BG_MUSIC);
            }
            if (backgroundClip != null) {
                backgroundClip.setFramePosition(0);
                backgroundClip.loop(Clip.LOOP_CONTINUOUSLY);
            }
        } catch (Exception ignored) {
            // Audio is non-critical — silently skip if file is missing or malformed
        }
    }

    public void stopBackgroundMusic() {
        if (backgroundClip != null && backgroundClip.isRunning()) {
            backgroundClip.stop();
        }
    }

    public void pauseBackgroundMusic() {
        stopBackgroundMusic(); // Clip does not support true pause; stop preserves position
    }

    public void resumeBackgroundMusic() {
        if (backgroundClip != null && !backgroundClip.isRunning()) {
            backgroundClip.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    public boolean isBackgroundMusicPlaying() {
        return backgroundClip != null && backgroundClip.isRunning();
    }

    // -------------------------------------------------------------------------
    // One-shot sound effects — played once and auto-closed.
    // -------------------------------------------------------------------------

    /** Play the win celebration sound (once). */
    public void playWinSound() {
        playOneShot(WIN_SOUND);
    }

    /** Play the lose sound effect (once). */
    public void playLoseSound() {
        playOneShot(LOSE_SOUND);
    }

    /** Play the confetti pop sound (once). */
    public void playConfettiSound() {
        playOneShot(CONFETTI_SFX);
    }

    // -------------------------------------------------------------------------
    // Internals
    // -------------------------------------------------------------------------

    /**
     * Loads a Clip from the classpath resource path.
     * Returns null silently if the resource does not exist — this allows
     * the app to run fine when audio files have not been placed in the folder.
     *
     * FUTURE: Replace this with an AudioFormat-aware loader if MP3 support
     * is needed (requires JavaFX MediaPlayer or an MP3 decoder library).
     */
    private Clip loadClip(String resourcePath) {
        try {
            InputStream stream = MusicManager.class.getResourceAsStream(resourcePath);
            if (stream == null) {
                return null; // File not present — skip silently
            }
            // BufferedInputStream required because AudioSystem.getAudioInputStream
            // needs mark/reset support.
            AudioInputStream audio = AudioSystem.getAudioInputStream(
                    new BufferedInputStream(stream));
            Clip clip = AudioSystem.getClip();
            clip.open(audio);
            return clip;
        } catch (UnsupportedAudioFileException | LineUnavailableException | IOException ignored) {
            return null;
        }
    }

    /**
     * Plays a resource as a one-shot clip.
     * The clip is automatically closed when playback finishes.
     */
    private void playOneShot(String resourcePath) {
        try {
            Clip clip = loadClip(resourcePath);
            if (clip == null) {
                return; // File not present — skip silently
            }
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.start();
        } catch (Exception ignored) {
            // Non-critical: never crash the game over missing audio
        }
    }
}
