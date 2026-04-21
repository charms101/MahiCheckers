package checkers.audio;

// =============================================================================
// AudioManager.java
// WHAT:  Central audio controller. Delegates background music to MusicManager
//        (file-based, replaceable) and generates synth sounds for move/king.
//        Also exposes playWinSound() and playLoseSound() used by WinnerUI.
// WHY:   Keeps synth-generation logic separate from file-loading logic (MusicManager).
// FUTURE: Add volume controls here if needed.
// =============================================================================

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class AudioManager {
    private static final float SAMPLE_RATE = 44_100f;

    // --- CHANGED: musicEnabled now controls both synth + MusicManager ---
    private final BooleanProperty musicEnabled = new SimpleBooleanProperty(true);

    // --- NEW: MusicManager handles file-based audio (bg_music.wav, etc.) ---
    private final MusicManager musicManager = new MusicManager();

    // Legacy synthesized background clip (used only when bg_music.wav is absent)
    private Clip backgroundClip;

    public AudioManager() {
        // When user toggles music, propagate to MusicManager
        musicEnabled.addListener((ignored, wasEnabled, isEnabled) -> {
            if (isEnabled) {
                startBackgroundMusic();
            } else {
                stopBackgroundMusic();
            }
        });
    }

    public BooleanProperty musicEnabledProperty() {
        return musicEnabled;
    }

    public boolean isMusicEnabled() {
        return musicEnabled.get();
    }

    public void toggleMusic() {
        musicEnabled.set(!musicEnabled.get());
    }

    // -------------------------------------------------------------------------
    // Background music — prefer file-based, fall back to synth
    // -------------------------------------------------------------------------

    /**
     * CHANGED: Now tries MusicManager (file-based) first.
     * Falls back to synthesized music only if bg_music.wav is missing.
     * Does NOT restart if already playing — safe to call on every screen switch.
     */
    public void startBackgroundMusic() {
        if (!musicEnabled.get()) {
            return;
        }

        // Try file-based music first (MusicManager)
        if (!musicManager.isBackgroundMusicPlaying()) {
            musicManager.startBackgroundMusic();
        }

        // If MusicManager started successfully, we're done
        if (musicManager.isBackgroundMusicPlaying()) {
            stopLegacySynthMusic(); // Don't play both at once
            return;
        }

        // Fallback: synthesized music (original behaviour)
        try {
            if (backgroundClip == null) {
                backgroundClip = createClip(generateBackgroundMusicWav());
            }
            if (backgroundClip != null && !backgroundClip.isRunning()) {
                backgroundClip.setFramePosition(0);
                backgroundClip.loop(Clip.LOOP_CONTINUOUSLY);
            }
        } catch (Exception ignored) {
        }
    }

    public void stopBackgroundMusic() {
        musicManager.stopBackgroundMusic();
        stopLegacySynthMusic();
    }

    private void stopLegacySynthMusic() {
        if (backgroundClip != null && backgroundClip.isRunning()) {
            backgroundClip.stop();
        }
    }

    // -------------------------------------------------------------------------
    // Sound effects
    // -------------------------------------------------------------------------

    public void playMoveSound() {
        playOneShot(generateToneWav(540, 0.09, 0.25, 0.9));
    }

    public void playKingSound() {
        playOneShot(generateSweepWav(720, 1080, 0.24, 0.30));
    }

    /**
     * NEW: Plays win_sound.wav from resources (or synthesized sweep if absent).
     * Called by WinnerUI when playerWon == true.
     */
    public void playWinSound() {
        musicManager.playWinSound();
        // Fallback synth fanfare if file not present
        playOneShot(generateSweepWav(440, 880, 0.5, 0.4));
    }

    /**
     * NEW: Plays lose_sound.wav from resources (or synthesized tone if absent).
     * Called by WinnerUI when playerWon == false.
     */
    public void playLoseSound() {
        musicManager.playLoseSound();
        // Fallback synth sad tone if file not present
        playOneShot(generateSweepWav(440, 220, 0.5, 0.3));
    }

    /**
     * NEW: Plays confetti.wav from resources.
     * Called by WinnerUI when confetti animation starts.
     */
    public void playConfettiSound() {
        musicManager.playConfettiSound();
    }

    // -------------------------------------------------------------------------
    // Synth helpers (unchanged from original)
    // -------------------------------------------------------------------------

    private void playOneShot(byte[] wavData) {
        try {
            Clip clip = createClip(wavData);
            if (clip != null) {
                clip.addLineListener(event -> {
                    LineEvent.Type type = event.getType();
                    if (type == LineEvent.Type.STOP || type == LineEvent.Type.CLOSE) {
                        clip.close();
                    }
                });
                clip.start();
            }
        } catch (Exception ignored) {
        }
    }

    private Clip createClip(byte[] wavData) throws IOException, UnsupportedAudioFileException, LineUnavailableException {
        AudioInputStream stream = AudioSystem.getAudioInputStream(new ByteArrayInputStream(wavData));
        Clip clip = AudioSystem.getClip();
        clip.open(stream);
        return clip;
    }

    private byte[] generateBackgroundMusicWav() {
        double seconds = 4.0;
        int sampleCount = (int) (SAMPLE_RATE * seconds);
        ByteBuffer pcm = ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN);

        double[] progression = {220.0, 261.63, 293.66, 246.94};
        int segment = sampleCount / progression.length;
        for (int i = 0; i < sampleCount; i++) {
            double frequency = progression[Math.min(progression.length - 1, i / segment)];
            double t = i / SAMPLE_RATE;
            double envelope = 0.22;
            double value = Math.sin(2 * Math.PI * frequency * t) * 0.35
                    + Math.sin(2 * Math.PI * (frequency / 2) * t) * 0.18
                    + Math.sin(2 * Math.PI * (frequency * 1.5) * t) * 0.08;
            short sample = (short) (Math.max(-1, Math.min(1, value * envelope)) * Short.MAX_VALUE);
            pcm.putShort(sample);
        }
        return wrapAsWav(pcm.array());
    }

    private byte[] generateToneWav(double frequency, double seconds, double attack, double decay) {
        int sampleCount = (int) (SAMPLE_RATE * seconds);
        ByteBuffer pcm = ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < sampleCount; i++) {
            double t = i / SAMPLE_RATE;
            double env = Math.min(1.0, i / (SAMPLE_RATE * attack));
            env *= Math.max(0.0, 1.0 - (i / (SAMPLE_RATE * seconds)) * decay);
            double value = Math.sin(2 * Math.PI * frequency * t) * env * 0.55;
            pcm.putShort((short) (value * Short.MAX_VALUE));
        }
        return wrapAsWav(pcm.array());
    }

    private byte[] generateSweepWav(double startFrequency, double endFrequency, double seconds, double volume) {
        int sampleCount = (int) (SAMPLE_RATE * seconds);
        ByteBuffer pcm = ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < sampleCount; i++) {
            double progress = (double) i / sampleCount;
            double frequency = startFrequency + (endFrequency - startFrequency) * progress;
            double t = i / SAMPLE_RATE;
            double env = Math.sin(Math.PI * progress);
            double value = Math.sin(2 * Math.PI * frequency * t) * env * volume;
            pcm.putShort((short) (value * Short.MAX_VALUE));
        }
        return wrapAsWav(pcm.array());
    }

    private byte[] wrapAsWav(byte[] pcmData) {
        try {
            AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
            try (ByteArrayInputStream input = new ByteArrayInputStream(pcmData);
                 AudioInputStream stream = new AudioInputStream(input, format, pcmData.length / 2);
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                AudioSystem.write(stream, javax.sound.sampled.AudioFileFormat.Type.WAVE, output);
                return output.toByteArray();
            }
        } catch (IOException exception) {
            return new byte[0];
        }
    }
}
