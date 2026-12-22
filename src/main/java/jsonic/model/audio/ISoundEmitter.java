package jsonic.model.audio;

/** Sound effects for Player and the items, implemented by Level. */
public interface ISoundEmitter {

    public void playSound(String id);

    public void playJingle(String name);
}
