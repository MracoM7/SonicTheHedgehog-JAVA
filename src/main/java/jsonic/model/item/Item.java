package jsonic.model.item;

import java.awt.Rectangle;

import jsonic.model.entity.ICollector;
import jsonic.utils.GameConstants;

/** Base class of the objects in the level. The sprites are in view.itemview. */
public class Item {

    // drawn height in tiles, bottom-anchored
    public float renderHeightTiles = 1f;

    // drawn width in tiles instead of the height (0 = not used)
    public float renderWidthTiles = 0f;

    // drawn behind the level image
    public boolean renderBehindVisuals = false;

    // horizontal scale, used by the Goal spin
    public float scaleX = 1f;

    // false mirrors the sprite
    public boolean facingRight = true;

    // fixed size in tiles, top-left anchored; overrides renderHeightTiles
    public int fixedFootprintWidthTiles  = 0;
    public int fixedFootprintHeightTiles = 0;

    public int worldX;
    public int worldY;

    public Rectangle solidArea = new Rectangle(0, 0, GameConstants.TILE_SIZE, GameConstants.TILE_SIZE);

    // onCollision() only when the player comes from above (Spring, Spike)
    public boolean requireLandingFromAbove = false;

    public boolean isCollected = false;
    public boolean pendingDelete = false;

    public void update() {
    }

    /** Called by Level when the player touches the item. */
    public void onCollision(ICollector collector) {
    }
}
