package jsonic.model.item;

import java.awt.Rectangle;

import jsonic.model.entity.ICollector;
import jsonic.utils.GameConstants;

/** BuzzBomber's shot: flies diagonally, passes through the terrain and hurts the player. */
public class BuzzBomberShot extends Item {

    private static final int SPEED_X = 2 * GameConstants.SCALE;
    private static final int SPEED_Y = 2 * GameConstants.SCALE;
    private static final int LIFESPAN_FRAMES = 120; // 2s
    private static final int ANIM_FRAME_SPEED = 8; // ticks per frame

    private final int direction; // -1 = left, +1 = right
    private int lifespan = LIFESPAN_FRAMES;

    private int animCounter = 0;
    public int frameIndex = 0;

    public BuzzBomberShot(int worldX, int worldY, int direction) {
        this.direction = direction;
        this.worldX = worldX;
        this.worldY = worldY;

        facingRight = direction > 0;

        // drawn at its exact position, not standing on a tile
        fixedFootprintWidthTiles = 1;
        fixedFootprintHeightTiles = 1;
        solidArea = new Rectangle(0, 0, GameConstants.TILE_SIZE, GameConstants.TILE_SIZE);
    }

    @Override
    public void update() {
        worldX += direction * SPEED_X;
        worldY += SPEED_Y;

        animCounter++;
        if (animCounter > ANIM_FRAME_SPEED) {
            // frames 0 and 1 (the spark) only once, then 2 and 3 in a loop
            frameIndex = switch (frameIndex) {
                case 0  -> 1;
                case 1  -> 2;
                case 2  -> 3;
                default -> 2;
            };
            animCounter = 0;
        }

        if (--lifespan <= 0) pendingDelete = true;
    }

    @Override
    public void onCollision(ICollector collector) {
        pendingDelete = true;
        collector.takeDamage();
    }
}
