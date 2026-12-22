package jsonic.view.renderer;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import jsonic.model.entity.Player;
import jsonic.model.entity.Player.PhysicsMode;
import jsonic.model.entity.Player.PlayerState;
import jsonic.model.item.BridgeLog;
import jsonic.model.item.Item;
import jsonic.model.tile.TileID;
import jsonic.utils.GameConstants;
import jsonic.view.DebugDraw;
import jsonic.view.Fonts;
import jsonic.view.SpriteLoader;
import jsonic.view.snapshot.PlayRenderSnapshot;

/** Draws the player and keeps its animation counters, which don't affect the physics. */
public class PlayerRenderer {

    private static final int BORED_THRESHOLD = 300;
    private static final int BORED_FRAME_DURATION = 25;
    // SPG (Animations): a frame lasts max(0, N - |speed|) ticks, speed in original pixels
    private static final float RUN_ANIM_MAX_NATIVE = 8f;
    private static final float ROLL_JUMP_ANIM_MAX_NATIVE = 4f;
    private static final int BALANCE_ANIM_SPEED = 20;
    private static final int SKID_ANIM_SPEED = 6;
    private static final int SKID_POSE_MIN_FRAMES = 15; // a skid can last only 2-3 frames
    private static final int PUSH_ANIM_SPEED = 8;
    private static final int HURT_ANIM_SPEED = 6;
    private static final float ROTATION_EASE_DEG_PER_FRAME = 9f;
    private static final float Y_EASE_PIXELS_PER_FRAME = 2f * GameConstants.SCALE;

    private static final int SPRITE_FEET_OFFSET_NATIVE = 20; // chosen by eye

    // debug
    private static final int SENSOR_LINE_THICKNESS = 5;
    private static final int SENSOR_MARKER_RADIUS = 5;
    private static final float DEBUG_TEXT_SIZE = 15f;
    private static final int DEBUG_TEXT_LINE_HEIGHT = 17;

    private BufferedImage idleSprite;
    private BufferedImage lookingUpSprite;
    private BufferedImage curlingUpSprite;
    private BufferedImage deathSprite;
    private BufferedImage bouncedUpSprite;
    private BufferedImage[] balanceSprites;
    private BufferedImage[] skidSprites;
    private BufferedImage[] pushingSprites;
    private BufferedImage[] hurtSprites;
    private BufferedImage[] runSprites;
    private BufferedImage[] fastSprites;
    private BufferedImage[] jumpSprites;
    private BufferedImage[] boredSprites;

    private int spriteCounter = 0;
    private int spriteNum = 0;
    private PlayerState previousState = PlayerState.IDLE;
    private float visualAngle = 0f;
    private float visualY = 0f;
    private float yOffset = 0f; // visualY = player y + yOffset, goes back to 0
    private float lastTrueY = 0f;
    private boolean wasOnGround = false;

    /** Frame counter of a looping animation that restarts when it stops. */
    private static final class LoopAnim {
        int counter, index;

        void tick(boolean active, int speed, int length) {
            if (!active) { counter = 0; index = 0; return; }
            if (++counter > speed) { index = (index + 1) % length; counter = 0; }
        }
    }

    // poses drawn over the base state, see selectSprite()
    private final LoopAnim balanceAnim = new LoopAnim();
    private final LoopAnim skidAnim = new LoopAnim();
    private final LoopAnim pushAnim = new LoopAnim();
    private final LoopAnim hurtAnim = new LoopAnim();
    private int skidPoseTimer = 0;

    public PlayerRenderer() {
        loadSprites();
    }

    /** Cuts the poses out of the sprite sheet, at fixed coordinates. */
    private void loadSprites() {
        BufferedImage sheet = SpriteLoader.load(getClass(), "/res/sprites/player/sonic.png");
        if (sheet == null) return;

        idleSprite = sheet.getSubimage(43, 257, 32, 40);
        lookingUpSprite = sheet.getSubimage(425, 257, 32, 40);
        curlingUpSprite = sheet.getSubimage(507, 265, 40, 32);
        deathSprite = sheet.getSubimage(287, 800, 34, 41);
        bouncedUpSprite = sheet.getSubimage(597, 253, 24, 48);

        balanceSprites = new BufferedImage[] {
            sheet.getSubimage(463, 439, 38, 40), sheet.getSubimage(535, 440, 33, 39) };
        skidSprites = new BufferedImage[] {
            sheet.getSubimage(481, 352, 30, 36), sheet.getSubimage(547, 352, 34, 36) };
        pushingSprites = new BufferedImage[] {
            sheet.getSubimage(407, 625, 29, 36), sheet.getSubimage(482, 624, 24, 37),
            sheet.getSubimage(548, 625, 28, 36), sheet.getSubimage(622, 624, 24, 37) };
        hurtSprites = new BufferedImage[] {
            sheet.getSubimage(39, 811, 40, 28), sheet.getSubimage(109, 811, 39, 27) };
        runSprites = new BufferedImage[] {
            sheet.getSubimage(46, 349, 24, 40), sheet.getSubimage(109, 347, 40, 40),
            sheet.getSubimage(178, 348, 32, 40), sheet.getSubimage(249, 349, 40, 40),
            sheet.getSubimage(319, 347, 40, 40), sheet.getSubimage(390, 348, 40, 40) };
        fastSprites = new BufferedImage[] {
            sheet.getSubimage(39, 532, 32, 40), sheet.getSubimage(109, 532, 32, 40),
            sheet.getSubimage(179, 533, 32, 39), sheet.getSubimage(249, 532, 32, 40) };
        jumpSprites = new BufferedImage[] {
            sheet.getSubimage(43, 625, 32, 32), sheet.getSubimage(113, 625, 32, 32),
            sheet.getSubimage(183, 625, 32, 32), sheet.getSubimage(253, 625, 32, 32),
            sheet.getSubimage(323, 625, 32, 32) };
        boredSprites = new BufferedImage[] {
            sheet.getSubimage(129, 257, 32, 40), sheet.getSubimage(199, 257, 32, 40),
            sheet.getSubimage(269, 257, 32, 40), sheet.getSubimage(339, 257, 32, 40) };
    }

    // drawing

    public void draw(Graphics2D g2, PlayRenderSnapshot snap, boolean animate) {
        Player player = snap.player;

        if (animate) updateAnimationLogic(player); // false while paused or game over
        BufferedImage image = selectSprite(player);

        if (image == null) return;

        int scale = GameConstants.SCALE;
        int spriteW = image.getWidth() * scale;
        int spriteH = image.getHeight() * scale;

        updateVisualY(player, snap.items);

        int screenCenterX = (int) player.getX() - snap.cameraX;
        int screenCenterY = (int) visualY - snap.cameraY;
        int visualOffsetY = SPRITE_FEET_OFFSET_NATIVE * scale;

        // sprite position relative to the player centre
        int relX = -(spriteW / 2);
        int relY;
        if (player.getCurrentState() == PlayerState.CROUCHING) {
            relY = player.getCurrentRadiusY() - spriteH; // feet on the bottom of the hitbox
        } else {
            relY = -visualOffsetY;
        }

        // rotation in 45° steps (SPG), reached gradually
        Graphics2D gg = (Graphics2D) g2.create();
        gg.translate(screenCenterX, screenCenterY);
        if (shouldRotate(player)) {
            visualAngle = approachAngle(visualAngle, snapTo45(player.getGroundAngle()), ROTATION_EASE_DEG_PER_FRAME);
        } else {
            visualAngle = 0f;
        }
        if (visualAngle != 0f) {
            // the physics angle is counter-clockwise with y up, the screen has y down
            gg.rotate(Math.toRadians(-visualAngle));
        }

        if (player.isFacingRight()) {
            gg.drawImage(image, relX, relY, spriteW, spriteH, null);
        } else {
            gg.drawImage(image, relX + spriteW, relY, -spriteW, spriteH, null);
        }
        gg.dispose();

        if (snap.debugMode) {
            drawDebugOverlay(g2, snap, player);
        }
    }

    /** Nearest multiple of 45°; ties go away from 0°, so 337.5° doesn't round to upright. */
    private float snapTo45(float angle) {
        float a = ((angle % 360f) + 360f) % 360f;
        float q = a / 45f;
        float steps = (a <= 180f) ? (float) Math.floor(q + 0.5f) : (float) Math.ceil(q - 0.5f);
        float snapped = (steps * 45f) % 360f;
        return (snapped < 0f) ? snapped + 360f : snapped;
    }

    /** Moves current toward target by at most maxDelta degrees, the short way round. */
    private float approachAngle(float current, float target, float maxDelta) {
        float diff = ((target - current + 540f) % 360f) - 180f;
        if (Math.abs(diff) <= maxDelta) return ((target % 360f) + 360f) % 360f;
        float next = current + Math.signum(diff) * maxDelta;
        return ((next % 360f) + 360f) % 360f;
    }

    /**
     * Smooths the drawn y on a step between two tiles. The y change that the movement along
     * the surface doesn't explain is absorbed and brought back to zero over a few frames, so
     * slopes and loops are not affected. Also adds the bend of the nearest bridge log.
     */
    private void updateVisualY(Player player, List<Item> items) {
        float trueY = player.getY();
        if (!player.isOnGround() || !wasOnGround) {
            yOffset = 0f;
        } else {
            float actualDelta = trueY - lastTrueY;
            float expectedDelta = -player.getGSpeed() * (float) Math.sin(Math.toRadians(player.getGroundAngle()));
            yOffset -= actualDelta - expectedDelta;
            yOffset = approachValue(yOffset, 0f, Y_EASE_PIXELS_PER_FRAME);
        }
        visualY = trueY + yOffset + nearestBridgeSag(player, items);
        lastTrueY = trueY;
        wasOnGround = player.isOnGround();
    }

    /** Bend of the closest bridge log within one tile, or 0. */
    private int nearestBridgeSag(Player player, List<Item> items) {
        BridgeLog nearest = null;
        float nearestDist = GameConstants.TILE_SIZE;
        for (Item item : items) {
            if (!(item instanceof BridgeLog log)) continue;
            float dist = Math.abs(player.getX() - log.worldX);
            if (dist < nearestDist) {
                nearest = log;
                nearestDist = dist;
            }
        }
        return nearest == null ? 0 : nearest.getSagOffset();
    }

    private float approachValue(float current, float target, float maxDelta) {
        float diff = target - current;
        if (Math.abs(diff) <= maxDelta) return target;
        return current + Math.signum(diff) * maxDelta;
    }

    /** The sprite follows the ground angle only on the ground and when not curled. */
    private boolean shouldRotate(Player player) {
        if (player.isDying()) return false;
        if (!player.isOnGround()) return false;
        switch (player.getCurrentState()) {
            case RUNNING:
            case IDLE:
            case LOOKING_UP:
            case CROUCHING:
            case BALANCE:
                return true;
            default:
                return false;
        }
    }

    // animation

    private void updateAnimationLogic(Player player) {
        hurtAnim.tick(player.isHitStun(), HURT_ANIM_SPEED, hurtSprites.length);
        pushAnim.tick(player.isPushing(), PUSH_ANIM_SPEED, pushingSprites.length);

        if (player.isSkidding()) skidPoseTimer = SKID_POSE_MIN_FRAMES;
        else if (skidPoseTimer > 0) skidPoseTimer--;
        skidAnim.tick(skidPoseTimer > 0, SKID_ANIM_SPEED, skidSprites.length);

        balanceAnim.tick(player.getCurrentState() == PlayerState.BALANCE, BALANCE_ANIM_SPEED, balanceSprites.length);

        // a new state starts from its first frame
        if (player.getCurrentState() != previousState) {
            spriteNum = 0;
            spriteCounter = 0;
            previousState = player.getCurrentState();
        }

        if (player.getCurrentState() == PlayerState.JUMPING || player.getCurrentState() == PlayerState.ROLLING) {
            float speedNative = Math.abs(player.isOnGround() ? player.getGSpeed() : player.getVelocityX()) / GameConstants.SCALE;
            int interval = (int) Math.max(0f, ROLL_JUMP_ANIM_MAX_NATIVE - speedNative);
            spriteCounter++;
            if (spriteCounter > interval) {
                spriteNum = (spriteNum + 1) % jumpSprites.length;
                spriteCounter = 0;
            }
        } else if (Math.abs(player.getGSpeed()) > 0.1f) {
            float speedNative = Math.abs(player.getGSpeed()) / GameConstants.SCALE;
            int interval = (int) Math.max(0f, RUN_ANIM_MAX_NATIVE - speedNative);
            spriteCounter++;
            if (spriteCounter > interval) {
                int maxFrames = (Math.abs(player.getGSpeed()) > player.getFastRunThreshold())
                    ? fastSprites.length : runSprites.length;
                spriteNum = (spriteNum + 1) % maxFrames;
                spriteCounter = 0;
            }
        } else if (player.getCurrentState() != PlayerState.IDLE) {
            spriteNum = 0;
            spriteCounter = 0;
        }
    }

    private BufferedImage selectSprite(Player player) {
        if (player.isDying()) return deathSprite;

        // poses that are not a PlayerState come first
        if (player.isHitStun()) return hurtSprites[hurtAnim.index];
        if (player.isBounced()) return bouncedUpSprite;
        if (player.isPushing()) return pushingSprites[pushAnim.index];
        if (skidPoseTimer > 0) return skidSprites[skidAnim.index];

        float absVel = Math.abs(player.getGSpeed());

        switch (player.getCurrentState()) {
            case JUMPING:
            case ROLLING:
                return jumpSprites[spriteNum % jumpSprites.length];
            case CROUCHING:
                return curlingUpSprite;
            case LOOKING_UP:
                return lookingUpSprite;
            case BALANCE:
                return balanceSprites[balanceAnim.index];
            case RUNNING:
                return (absVel > player.getFastRunThreshold())
                       ? fastSprites[spriteNum % fastSprites.length]
                       : runSprites[spriteNum % runSprites.length];
            case IDLE:
            default:
                return selectIdleOrBoredSprite(player.getIdleTimer());
        }
    }

    private BufferedImage selectIdleOrBoredSprite(int idleTimer) {
        if (idleTimer <= BORED_THRESHOLD) return idleSprite;

        int framesSinceBored = idleTimer - BORED_THRESHOLD;
        if (framesSinceBored < BORED_FRAME_DURATION * 2) {
            return boredSprites[framesSinceBored / BORED_FRAME_DURATION];
        }

        int loopFrames = framesSinceBored - (BORED_FRAME_DURATION * 2);
        return boredSprites[2 + ((loopFrames / BORED_FRAME_DURATION) % 2)];
    }

    // debug

    private void drawDebugOverlay(Graphics2D g2, PlayRenderSnapshot snap, Player player) {
        int dbgX = (int) player.getX() - player.getCurrentRadiusX() - snap.cameraX;
        int dbgY = (int) player.getY() - player.getCurrentRadiusY() - snap.cameraY;
        int hitboxW = player.getCurrentRadiusX() * 2;
        int hitboxH = player.getCurrentRadiusY() * 2;

        // physical rectangle, border drawn inward
        g2.setColor(Color.RED);
        DebugDraw.thickRect(g2, dbgX, dbgY, hitboxW, hitboxH, DebugDraw.HITBOX_BORDER_THICKNESS);

        // base line
        g2.setColor(Color.BLUE);
        g2.fillRect(dbgX, dbgY + hitboxH - SENSOR_LINE_THICKNESS, hitboxW, SENSOR_LINE_THICKNESS);

        // angle, ground speed and quadrant
        g2.setColor(Color.YELLOW);
        g2.setFont(Fonts.debugSized(DEBUG_TEXT_SIZE));
        g2.drawString(String.format("%.0f°", player.getGroundAngle()), dbgX, dbgY - 2 - DEBUG_TEXT_LINE_HEIGHT * 2);
        g2.drawString(String.format("G:%.1f", player.getGSpeed()), dbgX, dbgY - 2 - DEBUG_TEXT_LINE_HEIGHT);
        g2.drawString(player.getGravityMode().toString(), dbgX, dbgY - 2);

        drawVelocityArrow(g2, player, snap.cameraX, snap.cameraY);
        drawDownVector(g2, player, snap.cameraX, snap.cameraY);

        // sensor points, only on the floor
        if (player.getGravityMode() == PhysicsMode.FLOOR) {
            int leftSensorY = player.getDebugLeftSensorY();
            int rightSensorY = player.getDebugRightSensorY();
            int leftMarkerX = dbgX + 4;
            int rightMarkerX = dbgX + hitboxW - 4;

            g2.setColor(Color.MAGENTA);
            if (leftSensorY != TileID.NO_SURFACE) {
                g2.fillOval(leftMarkerX - SENSOR_MARKER_RADIUS, leftSensorY - snap.cameraY - 2 - SENSOR_MARKER_RADIUS,
                    SENSOR_MARKER_RADIUS * 2, SENSOR_MARKER_RADIUS * 2);
            }
            if (rightSensorY != TileID.NO_SURFACE) {
                g2.fillOval(rightMarkerX - SENSOR_MARKER_RADIUS, rightSensorY - snap.cameraY - 2 - SENSOR_MARKER_RADIUS,
                    SENSOR_MARKER_RADIUS * 2, SENSOR_MARKER_RADIUS * 2);
            }
        }
    }

    /** White line pointing "down" in the current quadrant. */
    private void drawDownVector(Graphics2D g2, Player player, int cameraX, int cameraY) {
        int cx = (int) player.getX() - cameraX;
        int cy = (int) player.getY() - cameraY;
        int len = player.getCurrentRadiusY();
        int dx = 0, dy = 0;
        switch (player.getGravityMode()) {
            case FLOOR:      dx =  0; dy =  1; break;
            case RIGHT_WALL: dx =  1; dy =  0; break;
            case CEILING:    dx =  0; dy = -1; break;
            case LEFT_WALL:  dx = -1; dy =  0; break;
        }
        g2.setColor(Color.WHITE);
        g2.drawLine(cx, cy, cx + dx * len, cy + dy * len);
        g2.fillOval(cx + dx * len - 3, cy + dy * len - 3, 6, 6);
    }

    /** Green arrow along the surface, longer with the speed. */
    private void drawVelocityArrow(Graphics2D g2, Player player, int cameraX, int cameraY) {
        if (Math.abs(player.getGSpeed()) < 0.5f) return;

        float rad = (float) Math.toRadians(player.getGroundAngle());
        int cx = (int) player.getX() - cameraX;
        int cy = (int) player.getY() - cameraY;
        int len = (int) Math.min(Math.abs(player.getGSpeed()) * 3, 40);
        float sign = Math.signum(player.getGSpeed());

        int endX = (int) (cx + Math.cos(rad) * len * sign);
        int endY = (int) (cy - Math.sin(rad) * len * sign);

        g2.setColor(Color.GREEN);
        g2.drawLine(cx, cy, endX, endY);
        g2.fillOval(endX - 3, endY - 3, 6, 6);
    }
}
