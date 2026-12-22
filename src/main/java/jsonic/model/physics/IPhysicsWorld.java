package jsonic.model.physics;

import jsonic.model.item.Item;

/** The world as seen by Player and the other entities. Implemented by Level. */
public interface IPhysicsWorld {

    // cast direction in world coordinates; Player turns its own "down" into one of these
    enum SensorDirection { DOWN, UP, LEFT, RIGHT }

    // result of a sensor cast: the surface found and its angle
    final class SensorResult {
        public final boolean found;
        public final int surface; // world y for DOWN/UP, world x for LEFT/RIGHT
        public final float angle; // degrees 0-360

        public static final SensorResult NONE = new SensorResult(false, jsonic.model.tile.TileID.NO_SURFACE, 0f);

        public SensorResult(boolean found, int surface, float angle) {
            this.found = found;
            this.surface = surface;
            this.angle = angle;
        }
    }

    /** Nearest surface from (tipX, tipY) along dir, between tip-lookBack and tip+lookFwd, or NONE. */
    public SensorResult castSensor(int tipX, int tipY, SensorDirection dir, int lookBack, int lookFwd);

    /** ID of the tile at the given world coordinates, AIR outside the map. */
    public int getTileIdAt(int worldX, int worldY);

    /** True if the tile is a slope. */
    public boolean isSlope(int tileID);

    /** Right edge of the level in world pixels. */
    public int getWorldWidth();

    /** Player's world x, used by the enemies. */
    public int getPlayerX();

    public void addRing();

    public int getRingCount();

    /** Scatters the rings after a hit. */
    public void loseRings();

    public void killPlayer();

    public void reachGoal();

    /** Adds an item during the game, e.g. a projectile. */
    public void spawnItem(Item item);
}
