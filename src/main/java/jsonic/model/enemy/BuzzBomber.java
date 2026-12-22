package jsonic.model.enemy;

import java.awt.Rectangle;

import jsonic.model.item.BuzzBomberShot;
import jsonic.model.physics.IPhysicsWorld;
import jsonic.utils.GameConstants;

/** Flying badnik: flies for a fixed time, turns around, and shoots once per flight when the player is close. */
public class BuzzBomber extends Enemy {

    private static final int PATROL_SPEED_NATIVE = 2; // the SPG says 4, too fast when playing
    private static final int PATROL_SPEED = PATROL_SPEED_NATIVE * GameConstants.SCALE;
    // timings from the SPG
    private static final int FLIGHT_FRAMES = 128;
    private static final int TURN_WAIT_FRAMES = 60;

    // shooting: wait with the gun out, fire, keep the pose for a while
    private static final int FIRE_TRIGGER_RADIUS = GameConstants.TILE_SIZE * 6;
    private static final int PRE_FIRE_FRAMES = 30;
    private static final int FIRE_HOLD_FRAMES = 60;

    private static final int WING_ANIM_SPEED = 2;
    private static final int WING_FRAME_COUNT = 2;
    private static final int EXHAUST_ANIM_SPEED = 8;
    private static final int EXHAUST_FRAME_COUNT = 2;

    // tip of the stinger in the fire sprite, where the shot starts
    private static final int STINGER_OFFSET_X = 29;
    private static final int STINGER_OFFSET_Y = 30;
    private static final int STINGER_NUDGE = 3;

    // size of buzzbomber_fire.png, needed to place the shot
    private static final int FIRE_SPRITE_WIDTH = 40;
    private static final int FIRE_SPRITE_HEIGHT = 32;

    private int direction = 1; // -1 = left, +1 = right
    private boolean turning = false;
    private int legTimer = FLIGHT_FRAMES;

    private boolean firedThisLeg = false;
    public boolean firing = false;
    private boolean shotFired = false;
    private int firePhaseTimer = 0;

    private int wingTimer = 0;
    public int wingIndex = 0;
    private int exhaustTimer = 0;
    public int exhaustIndex = 0;

    public BuzzBomber() {
        int scale = GameConstants.SCALE;
        solidArea = new Rectangle(0, 0, 48 * scale, 24 * scale);
    }

    @Override
    public void update(IPhysicsWorld world) {
        if (firing) {
            updateFiring(world);
        } else if (turning) {
            if (--legTimer <= 0) {
                direction = -direction;
                turning = false;
                legTimer = FLIGHT_FRAMES;
                firedThisLeg = false;
            }
        } else {
            worldX += direction * PATROL_SPEED;
            facingRight = direction > 0;

            if (--legTimer <= 0) {
                turning = true;
                legTimer = TURN_WAIT_FRAMES;
            } else {
                int centerX = worldX + solidArea.x + solidArea.width / 2;
                if (!firedThisLeg && Math.abs(world.getPlayerX() - centerX) < FIRE_TRIGGER_RADIUS) {
                    firing = true;
                    shotFired = false;
                    firePhaseTimer = PRE_FIRE_FRAMES;
                    firedThisLeg = true;
                    // turn toward the player
                    facingRight = world.getPlayerX() >= centerX;
                }
            }
        }
        // the wings always move, the exhaust only while flying
        if (++wingTimer > WING_ANIM_SPEED) {
            wingTimer = 0;
            wingIndex = (wingIndex + 1) % WING_FRAME_COUNT;
        }

        if (!firing && ++exhaustTimer > EXHAUST_ANIM_SPEED) {
            exhaustTimer = 0;
            exhaustIndex = (exhaustIndex + 1) % EXHAUST_FRAME_COUNT;
        }
    }

    private void updateFiring(IPhysicsWorld world) {
        if (--firePhaseTimer > 0) return;

        if (!shotFired) {
            fire(world);
            shotFired = true;
            firePhaseTimer = FIRE_HOLD_FRAMES;
        } else {
            firing = false;
        }
    }

    private void fire(IPhysicsWorld world) {
        int scale = GameConstants.SCALE;
        int drawW = FIRE_SPRITE_WIDTH * scale;
        int drawH = FIRE_SPRITE_HEIGHT * scale;
        int spriteLeft = worldX + solidArea.x + solidArea.width / 2 - drawW / 2;
        int spriteTop = worldY + solidArea.y + solidArea.height - drawH;

        // mirror the offset when facing left
        int stingerLocalX = facingRight ? STINGER_OFFSET_X * scale : drawW - STINGER_OFFSET_X * scale;
        int stingerX = spriteLeft + stingerLocalX;
        int stingerY = spriteTop + STINGER_OFFSET_Y * scale;

        int nudge = STINGER_NUDGE * scale;
        stingerX += (facingRight ? 1 : -1) * nudge;
        stingerY += nudge;

        // the shot is placed by its top-left corner: centre it on the stinger
        int half = GameConstants.TILE_SIZE / 2;
        world.spawnItem(new BuzzBomberShot(stingerX - half, stingerY - half, facingRight ? 1 : -1));
    }
}
