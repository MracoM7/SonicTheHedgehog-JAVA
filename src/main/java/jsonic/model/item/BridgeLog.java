package jsonic.model.item;

import jsonic.model.entity.ICameraTarget;
import jsonic.utils.GameConstants;

/** A bridge log. It bends under the player only graphically: the ground below is FULL tiles. */
public class BridgeLog extends Item {

    private static final float MAX_SAG = 4f * GameConstants.SCALE; // pixels
    private static final float SAG_SPREAD = 3f; // tiles on each side

    private final ICameraTarget target;
    private final int restY;

    public BridgeLog(ICameraTarget target, int worldX, int worldY) {
        this.target = target;
        this.worldX = worldX;
        this.worldY = worldY;
        this.restY = worldY;
    }

    @Override
    public void update() {
        float tilesFromPlayer = Math.abs(target.getX() - worldX) / GameConstants.TILE_SIZE;
        float sagAmount = Math.max(0f, 1f - tilesFromPlayer / SAG_SPREAD);
        worldY = restY + Math.round(MAX_SAG * sagAmount);
    }

    /** How much the log is bent; PlayerRenderer lowers the player by the same amount. */
    public int getSagOffset() { return worldY - restY; }
}
