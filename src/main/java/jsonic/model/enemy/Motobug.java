package jsonic.model.enemy;

import jsonic.model.physics.IPhysicsWorld;
import jsonic.model.physics.IPhysicsWorld.SensorDirection;
import jsonic.model.physics.IPhysicsWorld.SensorResult;
import jsonic.model.tile.TileID;
import jsonic.utils.GameConstants;

/**
 * Walking badnik: stops for a second at a wall or a ledge and turns around.
 * It has no gravity, it just stays on the ground surface.
 */
public class Motobug extends Enemy {

    private static final int PATROL_SPEED_NATIVE = 1; // pixels per frame
    private static final int PATROL_SPEED = PATROL_SPEED_NATIVE * GameConstants.SCALE;
    private static final int PROBE_AHEAD = 6;
    private static final int TURN_DELAY_FRAMES = 60;

    // steps up to a tile are climbed, higher ones are walls
    private static final int STEP_CLIMB_HEIGHT = GameConstants.TILE_SIZE + 8;
    private static final int GROUND_LOOK_DOWN = GameConstants.TILE_SIZE + 8;
    private static final int ANIM_FRAME_SPEED = 8;
    private static final int ANIM_FRAME_COUNT = 4;

    private static final int SMOKE_ANIM_SPEED = 2;
    private static final int SMOKE_FRAME_COUNT = 3;

    private int direction = -1; // -1 = left, +1 = right
    private boolean turning = false;
    private int turnTimer = 0;

    private int animCounter = 0;
    public int frameIndex = 0;

    private int smokeCounter = 0;
    public int smokeIndex = 0;

    public Motobug() {
        // 40x32 hitbox in the middle of the 48x32 sprite
        int scale = GameConstants.SCALE;
        solidArea = new java.awt.Rectangle(4 * scale, 0, 40 * scale, 32 * scale);
    }

    @Override
    public void update(IPhysicsWorld world) {
        if (turning) {
            if (++turnTimer >= TURN_DELAY_FRAMES) {
                direction = -direction;
                turning = false;
                turnTimer = 0;
            }
        } else if (obstacleAhead(world)) {
            turning = true;
            turnTimer = 0;
        } else {
            worldX += direction * PATROL_SPEED;
        }
        facingRight = direction > 0;

        // keep the feet on the ground
        int centerX = worldX + solidArea.x + solidArea.width / 2;
        int feetY = worldY + solidArea.y + solidArea.height;
        SensorResult ground = world.castSensor(centerX, feetY, SensorDirection.DOWN, STEP_CLIMB_HEIGHT, GROUND_LOOK_DOWN);
        if (ground.found) {
            worldY += ground.surface - feetY;
        }

        if (!turning) {
            animCounter++;
            if (animCounter > ANIM_FRAME_SPEED) {
                frameIndex = (frameIndex + 1) % ANIM_FRAME_COUNT;
                animCounter = 0;
            }
        }

        smokeCounter++;
        if (smokeCounter > SMOKE_ANIM_SPEED) {
            smokeIndex = (smokeIndex + 1) % SMOKE_FRAME_COUNT;
            smokeCounter = 0;
        }
    }

    /** True if a wall or a ledge blocks the current direction of travel. */
    private boolean obstacleAhead(IPhysicsWorld world) {
        int leadX = direction > 0
            ? worldX + solidArea.x + solidArea.width + PROBE_AHEAD
            : worldX + solidArea.x - PROBE_AHEAD;
        int feetY = worldY + solidArea.y + solidArea.height;

        // wall: something solid above the height of a step
        boolean wallAhead = world.getTileIdAt(leadX, feetY - STEP_CLIMB_HEIGHT) != TileID.AIR;

        // ledge: no ground ahead within a step
        SensorResult groundAhead = world.castSensor(leadX, feetY, SensorDirection.DOWN, STEP_CLIMB_HEIGHT, GROUND_LOOK_DOWN);

        return wallAhead || !groundAhead.found;
    }
}
