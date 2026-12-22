package jsonic.controller;

import jsonic.model.entity.ICameraTarget;
import jsonic.utils.GameConstants;

/**
 * Position of the view. Follows the player horizontally without delay and vertically
 * with a dead zone, and scrolls when the player looks up or crouches.
 */
public class Camera {

    // top-left corner of the view
    private float x;
    private float y;

    // vertical point followed by the camera; it moves only when the player leaves the dead zone
    private float trackerY = 0f;

    // chosen by playtesting
    private static final float PAN_SPEED = 4.0f; // pixels per frame
    private static final int DEADZONE_HEIGHT = GameConstants.TILE_SIZE; // half height of the dead zone

    private final int screenWidth;
    private final int screenHeight;
    private int worldWidth;
    private int worldHeight;

    private boolean isPanningUp = false;
    private boolean isPanningDown = false;
    private float panTargetY = 0f;

    private boolean initialized = false;

    public Camera(int screenWidth, int screenHeight) {
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
    }

    public void setWorldDimensions(int worldWidth, int worldHeight) {
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
    }

    public void update(ICameraTarget target) {
        if (!initialized) {
            snapToTarget(target);
        }

        // during the death fall the camera stops, so the player falls off screen
        if (target.isDying()) return;

        x = target.getX() - (screenWidth / 2f);

        float targetCamY = target.getY() - (screenHeight / 2f);
        if (targetCamY > trackerY + DEADZONE_HEIGHT) trackerY = targetCamY - DEADZONE_HEIGHT;
        else if (targetCamY < trackerY - DEADZONE_HEIGHT) trackerY = targetCamY + DEADZONE_HEIGHT;

        boolean pressingUp = target.isLookingUp();
        boolean pressingDown = target.isCurlingUp() && target.getVelocityX() == 0;

        if (pressingUp) {
            if (!isPanningUp) {
                // stop with the feet a tile above the bottom of the screen
                float targetFeetY = target.getY() + target.getCurrentRadiusY();
                panTargetY = targetFeetY + GameConstants.TILE_SIZE - screenHeight;
                isPanningUp = true;
                isPanningDown = false;
            }
            if (y > panTargetY) y = moveToward(y, panTargetY, PAN_SPEED);
        } else if (pressingDown) {
            if (!isPanningDown) {
                // stop a tile above the player, or a tile before the bottom of the level
                panTargetY = Math.min(target.getY() - GameConstants.TILE_SIZE, worldHeight - screenHeight - GameConstants.TILE_SIZE);
                isPanningDown = true;
                isPanningUp = false;
            }
            if (y < panTargetY) y = moveToward(y, panTargetY, PAN_SPEED);
        } else {
            isPanningUp = false;
            isPanningDown = false;
            // back to the tracker, at least as fast as the player (a spring is faster than PAN_SPEED)
            float catchUpSpeed = Math.max(PAN_SPEED * 2, Math.abs(target.getVelocityY()));
            y = moveToward(y, trackerY, catchUpSpeed);
        }

        clampToWorld();
    }

    /** Moves the camera onto the target at once, at the start and after a respawn. */
    public void snapToTarget(ICameraTarget target) {
        x = target.getX() - (screenWidth / 2f);
        y = target.getY() - (screenHeight / 2f);
        trackerY = y;
        initialized = true;
        isPanningUp = false;
        isPanningDown = false;
        clampToWorld();
    }

    private void clampToWorld() {
        x = Math.max(0, Math.min(worldWidth - screenWidth, x));
        y = Math.max(0, Math.min(worldHeight - screenHeight, y));
    }

    /** current moved toward target by at most step. */
    private static float moveToward(float current, float target, float step) {
        if (Math.abs(target - current) <= step) return target;
        return current + Math.signum(target - current) * step;
    }

    public float getX() { return x; }
    public float getY() { return y; }
}
