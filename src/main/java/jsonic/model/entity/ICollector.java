package jsonic.model.entity;

/** What an item can do to the player when they touch. Implemented by Player. */
public interface ICollector {

    public void addRing();

    public void takeDamage();

    public void reachGoal();

    /** Spring: sets the vertical speed and puts the player in the air. */
    public void launch(float velocityY);

    /** Small jump; Spike uses it so the player can't stand on it. */
    public void bounce();
}
