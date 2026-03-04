package main;

import java.net.URL;
import java.util.HashMap;
import javax.sound.sampled.*;

public class Sound {

    Clip clip;
    URL[] soundURL = new URL[30];
    long currentFrame;
    int currentSoundIndex = -1;

    // Clip cache — avoids re-opening the same audio file repeatedly
    private final HashMap<Integer, Clip> clipCache = new HashMap<>();

    // FOR OPTION STATE
    FloatControl fc;
    int volumeScale = 3;
    float volume;

    public Sound() {
        soundURL[0] = getClass().getResource("/sound/Background_music.wav");
        soundURL[1] = getClass().getResource("/sound/bootSE.wav");
        soundURL[2] = getClass().getResource("/sound/Receive_Damage.wav");
        soundURL[3] = getClass().getResource("/sound/Swing_Sword.wav");
        soundURL[4] = getClass().getResource("/sound/Zombie_hurt1.wav");
        soundURL[5] = getClass().getResource("/sound/Zombie_hurt2.wav");
        soundURL[6] = getClass().getResource("/sound/Zombie_death.wav");
        soundURL[7] = getClass().getResource("/sound/cursor.wav");
        soundURL[8] = getClass().getResource("/sound/pop.wav");
        soundURL[9] = getClass().getResource("/sound/drink.wav");
        soundURL[10] = getClass().getResource("/sound/fireball.wav");
        soundURL[11] = getClass().getResource("/sound/arrow.wav");
        soundURL[12] = getClass().getResource("/sound/Skeleton_hurt2.wav");
        soundURL[13] = getClass().getResource("/sound/Skeleton_hurt3.wav");
        soundURL[14] = getClass().getResource("/sound/Skeleton_death.wav");
        soundURL[15] = getClass().getResource("/sound/cut.wav");
        soundURL[16] = getClass().getResource("/sound/door.wav");
        soundURL[17] = getClass().getResource("/sound/door_close.wav");
        soundURL[18] = getClass().getResource("/sound/portial.wav");
        soundURL[19] = getClass().getResource("/sound/chest.wav");
        soundURL[20] = getClass().getResource("/sound/Golem_hurt1.wav");
        soundURL[21] = getClass().getResource("/sound/Golem_hurt2.wav");
        soundURL[22] = getClass().getResource("/sound/Golem_death.wav");
        soundURL[23] = getClass().getResource("/sound/Golem_damage.wav");
        soundURL[24] = getClass().getResource("/sound/Sheild.wav");
        soundURL[25] = getClass().getResource("/sound/victory.wav");
        soundURL[26] = getClass().getResource("/sound/gameover.wav");
        soundURL[27] = getClass().getResource("/sound/dungeon.wav");
        soundURL[28] = getClass().getResource("/sound/bossfight.wav");

        // Log any missing sound resources at startup
        for (int i = 0; i < soundURL.length; i++) {
            if (soundURL[i] == null && i <= 28) {
                System.err.println("[Sound] WARNING: Missing sound resource at index " + i);
            }
        }
    }

    /**
     * Opens a clip for sound index i. Uses cache for short sound effects.
     * Long tracks (music) are loaded fresh each time to save memory.
     */
    public void setFile(int i) {
        try {
            // Validate index
            if (i < 0 || i >= soundURL.length || soundURL[i] == null) {
                System.err.println("[Sound] No sound resource for index: " + i);
                clip = null;
                fc = null;
                return;
            }

            // Close previous clip if it's not cached
            closeCurrentClip();

            currentSoundIndex = i;

            // Try cache first (for short sound effects, not long music tracks)
            if (clipCache.containsKey(i)) {
                Clip cached = clipCache.get(i);
                if (cached.isOpen()) {
                    clip = cached;
                    applyVolumeControl();
                    return;
                } else {
                    // Clip was closed externally, remove from cache
                    clipCache.remove(i);
                }
            }

            // Open the audio stream
            AudioInputStream audioStream = AudioSystem.getAudioInputStream(soundURL[i]);

            // Convert to a format guaranteed to work on both macOS and Windows:
            // signed 16-bit PCM, same sample rate and channels as source
            AudioFormat baseFormat = audioStream.getFormat();
            AudioFormat targetFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    baseFormat.getSampleRate(),
                    16,
                    baseFormat.getChannels(),
                    baseFormat.getChannels() * 2, // frameSize = channels * 2 bytes
                    baseFormat.getSampleRate(),
                    false // little-endian (standard for WAV)
            );

            // Only convert if formats differ
            if (!baseFormat.matches(targetFormat)) {
                if (AudioSystem.isConversionSupported(targetFormat, baseFormat)) {
                    audioStream = AudioSystem.getAudioInputStream(targetFormat, audioStream);
                }
                // If conversion not supported, try the original format anyway
            }

            clip = AudioSystem.getClip();
            clip.open(audioStream);
            audioStream.close();

            applyVolumeControl();

            // Cache short sound effects (not long music/ambient tracks)
            // Music indices: 0 (background), 25 (victory), 26 (gameover), 27 (dungeon), 28
            // (bossfight)
            if (i != 0 && i != 25 && i != 26 && i != 27 && i != 28) {
                clipCache.put(i, clip);
            }

        } catch (UnsupportedAudioFileException e) {
            System.err.println("[Sound] Unsupported audio format for index " + i + ": " + soundURL[i]);
            clip = null;
            fc = null;
        } catch (Exception e) {
            System.err.println("[Sound] Failed to load audio index " + i + ": " + e.getMessage());
            clip = null;
            fc = null;
        }
    }

    public void play() {
        if (clip == null)
            return;
        try {
            clip.setFramePosition(0);
            clip.start();
        } catch (Exception e) {
            System.err.println("[Sound] Error during play: " + e.getMessage());
        }
    }

    public void loop() {
        if (clip == null)
            return;
        try {
            clip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (Exception e) {
            System.err.println("[Sound] Error during loop: " + e.getMessage());
        }
    }

    public void stop() {
        if (clip == null)
            return;
        try {
            clip.stop();
        } catch (Exception e) {
            System.err.println("[Sound] Error during stop: " + e.getMessage());
        }
    }

    public void pause() {
        if (clip == null || !clip.isRunning())
            return;
        try {
            currentFrame = clip.getMicrosecondPosition();
            clip.stop();
        } catch (Exception e) {
            System.err.println("[Sound] Error during pause: " + e.getMessage());
        }
    }

    public void resume() {
        if (currentSoundIndex < 0)
            return;
        try {
            // Reload the same file
            setFile(currentSoundIndex);
            if (clip != null) {
                clip.setMicrosecondPosition(currentFrame);
                clip.start();
            }
        } catch (Exception e) {
            System.err.println("[Sound] Error during resume: " + e.getMessage());
        }
    }

    public void checkVolume() {
        switch (volumeScale) {
            case 0:
                volume = -80f;
                break;
            case 1:
                volume = -20f;
                break;
            case 2:
                volume = -12f;
                break;
            case 3:
                volume = -5f;
                break;
            case 4:
                volume = 1f;
                break;
            case 5:
                volume = 6f;
                break;
        }
        applyVolumeControl();
    }

    /** Safely applies the current volume to the active clip's gain control. */
    private void applyVolumeControl() {
        if (clip == null || !clip.isOpen()) {
            fc = null;
            return;
        }
        try {
            fc = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            // Clamp volume within the control's supported range
            float min = fc.getMinimum();
            float max = fc.getMaximum();
            fc.setValue(Math.max(min, Math.min(max, volume)));
        } catch (IllegalArgumentException e) {
            // MASTER_GAIN not supported on this system — ignore silently
            fc = null;
        }
    }

    /** Closes the current clip if it is not in the cache. */
    private void closeCurrentClip() {
        if (clip != null && !clipCache.containsValue(clip)) {
            try {
                clip.stop();
                clip.close();
            } catch (Exception ignored) {
            }
        }
        clip = null;
        fc = null;
    }

    /** Releases all cached clips. Call on game shutdown if needed. */
    public void dispose() {
        closeCurrentClip();
        for (Clip c : clipCache.values()) {
            try {
                c.stop();
                c.close();
            } catch (Exception ignored) {
            }
        }
        clipCache.clear();
    }
}
