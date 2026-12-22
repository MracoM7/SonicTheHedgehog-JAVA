package jsonic.model.item;

import java.awt.Rectangle;

import jsonic.utils.GameConstants;

/** Rock: a solid obstacle (the tiles under it are made FULL by Level.spawnSolidObstacle()). */
public class Rock extends Item {

    public Rock() {
        renderHeightTiles = 2;

        // 3x2 tiles, the area spawnSolidObstacle() makes solid
        int ts = GameConstants.TILE_SIZE;
        solidArea = new Rectangle(-ts, -ts, ts * 3, ts * 2);
    }
}
