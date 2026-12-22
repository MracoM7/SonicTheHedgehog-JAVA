package jsonic.view.audio;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/**
 * Plays the sound effects, the jingles and the level music. The effects are read once
 * and kept in memory, but each one plays on its own Clip, so two equal effects don't cut each other.
 */
public final class AudioManager {

    private static final String SFX_PATH = "/res/audio/sfx/";
    private static final String JINGLE_PATH = "/res/audio/jingles/";

    private static final Map<String, byte[]> sfxCache = new HashMap<>();
    private static Clip musicClip;

    // opening an audio line takes time, so the effects are opened on these threads, not on the game loop
    private static final ExecutorService sfxExecutor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "AudioManager-sfx");
        t.setDaemon(true);
        return t;
    });

    private static boolean muted = false;
    private static String pendingMusic = null; // started again when the audio is turned back on

    private AudioManager() {}

    public static boolean isMuted() {
        return muted;
    }

    public static void toggleMuted() {
        muted = !muted;
        if (muted) stopMusic();
        else if (pendingMusic != null) playMusic(pendingMusic);
    }

    public static void playSfx(String name) {
        if (muted) return;

        byte[] data = sfxCache.computeIfAbsent(name, n -> loadBytes(SFX_PATH + n + ".wav"));
        if (data == null) return;

        sfxExecutor.execute(() -> {
            try {
                playOnce(AudioSystem.getAudioInputStream(new BufferedInputStream(new ByteArrayInputStream(data))));
            } catch (LineUnavailableException | UnsupportedAudioFileException | IOException e) {
                System.err.println("AudioManager: failed to play sfx '" + name + "': " + e);
            }
        });
    }

    /** Plays a music in a loop, in place of the current one. */
    public static void playMusic(String path) {
        pendingMusic = path;
        stopMusic();
        if (muted || path == null) return;
        try (InputStream raw = AudioManager.class.getResourceAsStream(path)) {
            if (raw == null) {
                System.err.println("AudioManager: music not found: " + path);
                return;
            }
            AudioInputStream ais = AudioSystem.getAudioInputStream(new BufferedInputStream(raw));
            musicClip = AudioSystem.getClip();
            musicClip.open(ais);
            setVolume(musicClip, -8f); // music lower than the effects
            musicClip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (LineUnavailableException | UnsupportedAudioFileException | IOException e) {
            System.err.println("AudioManager: failed to play music '" + path + "': " + e);
        }
    }

    /** Stops the music and plays a jingle once (e.g. the end of the act). */
    public static void playJingle(String name) {
        stopMusic();
        if (muted) return;
        try (InputStream raw = AudioManager.class.getResourceAsStream(JINGLE_PATH + name + ".wav")) {
            if (raw == null) {
                System.err.println("AudioManager: jingle not found: " + name);
                return;
            }
            playOnce(AudioSystem.getAudioInputStream(new BufferedInputStream(raw)));
        } catch (LineUnavailableException | UnsupportedAudioFileException | IOException e) {
            System.err.println("AudioManager: failed to play jingle '" + name + "': " + e);
        }
    }

    public static void stopMusic() {
        if (musicClip != null) {
            musicClip.stop();
            musicClip.close();
            musicClip = null;
        }
    }

    // plays a sound on a new Clip, closed when it ends
    private static void playOnce(AudioInputStream ais) throws LineUnavailableException, IOException {
        Clip clip = AudioSystem.getClip();
        clip.open(ais);
        clip.addLineListener(event -> {
            if (event.getType() == LineEvent.Type.STOP) clip.close();
        });
        clip.start();
    }

    private static void setVolume(Clip clip, float decibels) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), decibels)));
    }

    private static byte[] loadBytes(String path) {
        try (InputStream in = AudioManager.class.getResourceAsStream(path)) {
            if (in == null) {
                System.err.println("AudioManager: sfx not found: " + path);
                return null;
            }
            return in.readAllBytes();
        } catch (IOException e) {
            System.err.println("AudioManager: failed to read " + path + ": " + e);
            return null;
        }
    }
}
