package jsonic.model.audio;

/** Audio for Level, implemented in the View (AudioPlayerAdapter). */
public interface IAudioPlayer {

    public void playSfx(String id);

    public void playMusic(String path);

    public void playJingle(String name);

    public void stopMusic();
}
