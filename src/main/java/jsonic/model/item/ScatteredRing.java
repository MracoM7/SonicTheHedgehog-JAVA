package jsonic.model.item;

import jsonic.model.entity.ICollector;
import jsonic.model.physics.IPhysicsWorld;
import jsonic.model.physics.IPhysicsWorld.SensorDirection;
import jsonic.model.physics.IPhysicsWorld.SensorResult;
import jsonic.utils.GameConstants;

/** A ring lost after a hit: it falls, bounces on the ground and disappears after a while. */
public class ScatteredRing extends Ring {

    private static final float GRAVITY = (56f / 256f) * GameConstants.SCALE; // same as the player
    private static final float BOUNCE_DAMPING = 0.6f; // velocity kept after each bounce
    private static final float HORIZONTAL_DRAG = 0.85f; // per-bounce horizontal slowdown
    private static final float SETTLE_VELOCITY = 1.5f * GameConstants.SCALE; // below this, stop bouncing
    private static final int LIFESPAN_FRAMES = 180; // 3s
    private static final int GROUND_LOOK_UP = GameConstants.TILE_SIZE;
    private static final int GROUND_LOOK_DOWN = GameConstants.TILE_SIZE / 4;
    private static final int SIDE_LOOK_FWD = GameConstants.TILE_SIZE / 4;
    // the rings start on the player, so they can't be collected right away
    private static final int PICKUP_DELAY_FRAMES = 15;

    private final IPhysicsWorld world;
    private float vx, vy;
    private int lifespan = LIFESPAN_FRAMES;
    private int pickupDelay = PICKUP_DELAY_FRAMES;
    private boolean settled = false;

    public ScatteredRing(IPhysicsWorld world, int worldX, int worldY, float vx, float vy) {
        this.world = world;
        this.worldX = worldX;
        this.worldY = worldY;
        this.vx = vx;
        this.vy = vy;
    }

    @Override
    public void update() {
        if (isCollected) {
            super.update(); // only the sparkle
            return;
        }

        lifespan--;
        if (lifespan <= 0) {
            pendingDelete = true;
            return;
        }
        if (pickupDelay > 0) pickupDelay--;

        if (!settled) {
            vy += GRAVITY;
            worldX += Math.round(vx);
            worldY += Math.round(vy);
            bounceOffWallIfNeeded();
            bounceOffGroundIfNeeded();
        }

        super.update();
    }

    private void bounceOffGroundIfNeeded() {
        int centerX = worldX + solidArea.x + solidArea.width / 2;
        int bottomY = worldY + solidArea.y + solidArea.height;

        SensorResult ground = world.castSensor(
            centerX, bottomY, SensorDirection.DOWN, GROUND_LOOK_UP + Math.round(Math.abs(vy)), GROUND_LOOK_DOWN);
        if (!ground.found || bottomY < ground.surface) return;

        worldY -= bottomY - ground.surface;

        if (Math.abs(vy) < SETTLE_VELOCITY && Math.abs(vx) < SETTLE_VELOCITY) {
            settled = true;
            vx = 0;
            vy = 0;
        } else {
            vy = -vy * BOUNCE_DAMPING;
            vx *= HORIZONTAL_DRAG;
        }
    }

    private void bounceOffWallIfNeeded() {
        if (vx == 0f) return;

        boolean movingRight = vx > 0;
        int centerY = worldY + solidArea.y + solidArea.height / 2;
        int edgeX = movingRight ? worldX + solidArea.x + solidArea.width : worldX + solidArea.x;
        SensorDirection dir = movingRight ? SensorDirection.RIGHT : SensorDirection.LEFT;

        SensorResult wall = world.castSensor(
            edgeX, centerY, dir, Math.round(Math.abs(vx)), SIDE_LOOK_FWD);
        if (!wall.found) return;
        boolean tunneled = movingRight ? edgeX > wall.surface : edgeX < wall.surface;
        if (!tunneled) return;

        worldX += wall.surface - edgeX;
        vx = -vx * BOUNCE_DAMPING;
    }

    @Override
    public void onCollision(ICollector collector) {
        if (pickupDelay > 0) return;
        super.onCollision(collector);
    }
}
