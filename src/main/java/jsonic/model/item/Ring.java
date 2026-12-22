package jsonic.model.item;

import java.awt.Rectangle;

import jsonic.model.entity.ICollector;
import jsonic.utils.GameConstants;

/** A ring: spins in the level, sparkles when collected and then disappears. */
public class Ring extends Item {

    private static final int NORMAL_ANIM_SPEED = 10;
    private static final int SPARK_ANIM_SPEED = 4;
    private static final int FRAME_COUNT = 4;

    private int spriteCounter = 0;
    public int spriteNum = 0;

    public Ring() {

        // half-tile hitbox in the middle of the tile
        int ts = GameConstants.TILE_SIZE;
        solidArea = new Rectangle(ts / 4, ts / 4, ts / 2, ts / 2);
    }

    @Override
    public void update() {
        updateAnimation();
    }

    private void updateAnimation() {
        if (pendingDelete) return;

        spriteCounter++;

        if (!isCollected) {
            if (spriteCounter > NORMAL_ANIM_SPEED) {
                spriteNum = (spriteNum + 1) % FRAME_COUNT;
                spriteCounter = 0;
            }
        } else {
            if (spriteCounter > SPARK_ANIM_SPEED) {
                spriteNum++;
                spriteCounter = 0;
                if (spriteNum >= FRAME_COUNT) {
                    pendingDelete = true;
                    return;
                }
            }
        }
    }

    @Override
    public void onCollision(ICollector collector) {
        if (isCollected) return;

        collector.addRing();
        isCollected = true;

        spriteNum = 0;
        spriteCounter = 0;
    }
}
