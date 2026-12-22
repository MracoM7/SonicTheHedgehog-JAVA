package jsonic.model.enemy;

import jsonic.model.physics.IPhysicsWorld;
import jsonic.utils.GameConstants;

/** Badnik that keeps jumping out of the water near the bridges. */
public class Chopper extends Enemy {

    // values from the SPG
    private static final float GRAVITY = (24f / 256f) * GameConstants.SCALE;
    private static final float LAUNCH_VELOCITY = -7f * GameConstants.SCALE;
    private static final int ANIM_FRAME_SPEED = 10;
    private static final int ANIM_FRAME_COUNT = 2;

    private boolean initialized = false;
    private int spawnY;

    private float yPos;
    private float velocityY;

    private int animCounter = 0;
    public int frameIndex = 0;

    public Chopper() {
        // 24x32 hitbox (SPG radii 12 and 16)
        int scale = GameConstants.SCALE;
        solidArea = new java.awt.Rectangle(4 * scale, 0, 24 * scale, 32 * scale);
    }

    @Override
    public void update(IPhysicsWorld world) {
        if (!initialized) {
            spawnY = worldY;
            yPos = spawnY;
            velocityY = LAUNCH_VELOCITY;
            initialized = true;
        }

        velocityY += GRAVITY;
        yPos += velocityY;
        if (yPos >= spawnY) {
            yPos = spawnY;
            velocityY = LAUNCH_VELOCITY;
        }
        worldY = Math.round(yPos);

        animCounter++;
        if (animCounter > ANIM_FRAME_SPEED) {
            frameIndex = (frameIndex + 1) % ANIM_FRAME_COUNT;
            animCounter = 0;
        }
    }
}
