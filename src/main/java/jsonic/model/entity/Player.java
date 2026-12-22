package jsonic.model.entity;

import jsonic.model.audio.ISoundEmitter;
import jsonic.model.input.InputSnapshot;
import jsonic.model.physics.IPhysicsWorld;
import jsonic.model.physics.IPhysicsWorld.SensorDirection;
import jsonic.model.physics.IPhysicsWorld.SensorResult;
import jsonic.model.tile.TileID;
import jsonic.utils.GameConstants;

/** Player physics, following the Sonic Physics Guide (SPG): ground speed, ground angle and four gravity quadrants. */
public class Player extends Entity implements ICameraTarget, ICollector {

    private final IPhysicsWorld world;
    private final ISoundEmitter soundEmitter;

    private final int spawnCol;
    private final int spawnRow;

    private static final int SCALE = GameConstants.SCALE;

    // radii from the centre (SPG: Characters)
    private static final int BASE_RADIUS_X = 9 * SCALE;
    private static final int BASE_RADIUS_Y = 19 * SCALE;
    private static final int ROLL_RADIUS_X = 7 * SCALE;
    private static final int ROLL_RADIUS_Y = 14 * SCALE;

    // hitbox for items and enemies, smaller than the radii above
    private static final int HITBOX_RADIUS_X = 8 * SCALE;
    private static final int HITBOX_RADIUS_Y = 16 * SCALE;

    private static final int PUSH_RADIUS = 10 * SCALE;

    // radii of the current pose (standing or curled)
    private int currentRadiusX = BASE_RADIUS_X;
    private int currentRadiusY = BASE_RADIUS_Y;

    // the two obstacle probes sit this far in from the head and the feet
    private static final int WALL_PROBE_INSET = 6 * SCALE;

    // how high checkObstacleAt() looks for the top of a column
    private static final int WALL_TOP_SEARCH = 8 * GameConstants.TILE_SIZE;

    // ground sensor reach above and below the feet
    private static final int SENSOR_LOOK_UP = 8 * SCALE;
    private static final int SENSOR_LOOK_DOWN = GameConstants.TILE_SIZE; // over two tiles a 22.5° slope drops almost one tile

    // SPG values are in 1/256 of a pixel (SPG: Forces)
    private static final float GRAVITY = (56f / 256f) * SCALE;
    private static final float HURT_GRAVITY = (48f / 256f) * SCALE; // used while hitStun
    private static final float JUMP_STRENGTH = -(6f + (128f / 256f)) * SCALE;
    private static final float SHORT_JUMP_CUT = -4.0f * SCALE;
    private static final float MAX_SPEED = 6.0f * SCALE;
    private static final float FAST_RUN_THRESHOLD = MAX_SPEED * 0.8f; // skid pose and fast run sprite
    private static final float ABS_MAX_SPEED = 16.0f * SCALE;
    private static final float ACCELERATION = (12f / 256f) * SCALE;
    private static final float DECELERATION = (128f / 256f) * SCALE;
    private static final float FRICTION = (12f / 256f) * SCALE;
    private static final float ROLL_FRICTION = (6f / 256f) * SCALE;
    private static final float ROLL_BRAKE = (32f / 256f) * SCALE;
    private static final float AIR_ACCELERATION = (24f / 256f) * SCALE;

    private static final float SLOPE_GRAVITY = (32f / 256f) * SCALE;
    private static final float SLOPE_ROLL_UP = (20f / 256f) * SCALE;
    private static final float SLOPE_ROLL_DOWN = (80f / 256f) * SCALE;

    private static final float FALL_THRESHOLD = 2.5f * SCALE;

    // getting hit (SPG: Getting Hit)
    private static final float HURT_KNOCKBACK_X = 2.0f * SCALE;
    private static final float HURT_KNOCKBACK_Y = -4.0f * SCALE;
    private static final int INVULNERABILITY_FRAMES = 120; // 2s
    private static final float DEATH_LAUNCH_VELOCITY = -7.0f * SCALE;

    // bounce after defeating an enemy, as a fraction of a jump; chosen by playtesting
    private static final float ENEMY_BOUNCE_FACTOR = 0.6f;

    private static final float MOVING_THRESHOLD = 0.1f;
    private static final float ROLL_SPEED_THRESHOLD = 1.5f;
    private static final float CROUCH_FRICTION = 0.8f;
    private static final float ANGLE_SNAP_EPSILON = 0.5f;
    // max angle difference for a slope or loop ahead to count as the same surface
    private static final float OBSTACLE_ANGLE_THRESHOLD = 60f;

    // landing angle ranges (SPG: Slope Physics)
    private static final float LANDING_FLAT_LO = 339f;
    private static final float LANDING_FLAT_HI = 23f;
    private static final float LANDING_SLOPE_LO = 316f;
    private static final float LANDING_SLOPE_HI = 45f;

    // quadrant hysteresis, see stillInQuadrant()
    private static final float QUADRANT_HYSTERESIS_DEG = 6f;

    private float velX = 0f;
    private float velY = 0f;
    private float gSpeed = 0f; // speed along the surface
    private float groundAngle = 0f; // 0-360, counter-clockwise

    public enum PlayerState {
        IDLE, RUNNING, JUMPING, ROLLING, CROUCHING, LOOKING_UP, BALANCE
    }
    private PlayerState currentState = PlayerState.IDLE;

    public enum PhysicsMode { FLOOR, RIGHT_WALL, CEILING, LEFT_WALL }
    private PhysicsMode currentGravityMode = PhysicsMode.FLOOR;

    // "down" and "forward" for the current quadrant, see computeModeVectors()
    private int downX, downY;
    private int perpX, perpY;
    private int downSign;
    private boolean axisVertical;
    private SensorDirection downDir;

    private boolean onGround = false;
    private boolean canJump = true;
    private boolean facingRight = true;

    // only used to pick a sprite
    private boolean skidding = false;
    private boolean pushing = false;
    private boolean wasSkidding = false; // plays the skid sound once

    // true from a hit until landing; while true the player can't defeat enemies
    private boolean hitStun = false;

    // frames left in the spring pose
    private int bounceTimer = 0;
    private static final int BOUNCE_POSE_FRAMES = 20;

    // true from a spring launch until landing, so releasing jump doesn't cut the launch
    private boolean springLaunched = false;

    // true while the death fall plays
    private boolean dying = false;

    private int idleTimer = 0;
    private int invulnerableTimer = 0;

    private int debugSensorLeftY = TileID.NO_SURFACE;
    private int debugSensorRightY = TileID.NO_SURFACE;

    public Player(IPhysicsWorld world, ISoundEmitter soundEmitter, int spawnCol, int spawnRow) {
        this.world = world;
        this.soundEmitter = soundEmitter;
        this.spawnCol = spawnCol;
        this.spawnRow = spawnRow;
        setSpawnPosition(spawnCol, spawnRow);
        computeModeVectors();
    }

    private void setSpawnPosition(int col, int row) {
        x = col * GameConstants.TILE_SIZE + BASE_RADIUS_X;
        y = row * GameConstants.TILE_SIZE + BASE_RADIUS_Y;
    }

    public void reset() {
        setSpawnPosition(spawnCol, spawnRow);
        velX = 0f;
        velY = 0f;
        gSpeed = 0f;
        groundAngle = 0f;

        onGround = false;
        canJump = true;
        facingRight = true;
        idleTimer = 0;
        invulnerableTimer = 0;
        skidding = false;
        pushing = false;
        dying = false;
        hitStun = false;
        bounceTimer = 0;
        springLaunched = false;

        currentState = PlayerState.IDLE;
        currentGravityMode = PhysicsMode.FLOOR;
        computeModeVectors();
    }

    // update

    public void update(InputSnapshot input) {
        if (dying) {
            velY += GRAVITY;
            y += velY;
            return;
        }

        updatePhysicsGeometry();

        if (invulnerableTimer > 0) invulnerableTimer--;
        if (bounceTimer > 0) bounceTimer--;

        if (!input.spacePressed) canJump = true;

        boolean isMoving = input.leftPressed || input.rightPressed
                        || input.upPressed || input.downPressed;
        if (onGround && Math.abs(gSpeed) < MOVING_THRESHOLD && !isMoving) idleTimer++;
        else idleTimer = 0;

        // jump along the surface normal (SPG: Forces)
        if (input.spacePressed && onGround && canJump) {
            float rad = (float) Math.toRadians(groundAngle);
            velX = gSpeed * (float) Math.cos(rad) + JUMP_STRENGTH * (float) Math.sin(rad);
            velY = -gSpeed * (float) Math.sin(rad) + JUMP_STRENGTH * (float) Math.cos(rad);
            onGround = false;
            canJump = false;
            currentState = PlayerState.JUMPING;
            groundAngle = 0f;
            currentGravityMode = PhysicsMode.FLOOR;
            soundEmitter.playSound("jump");
        }

        // variable jump height: releasing the key cuts the jump
        if (!input.spacePressed && !onGround && !springLaunched && velY < SHORT_JUMP_CUT) {
            velY = SHORT_JUMP_CUT;
        }

        updateActionState(input);

        if (onGround) groundUpdate(input);
        else airUpdate(input);

        if (x <= 0) {
            x = 0;
            if (velX < 0) velX = 0;
            if (gSpeed < 0) gSpeed = 0;
        }
        float rightEdge = world.getWorldWidth() - currentRadiusX;
        if (x >= rightEdge) {
            x = rightEdge;
            if (velX > 0) velX = 0;
            if (gSpeed > 0) gSpeed = 0;
        }
    }

    // ground

    private void groundUpdate(InputSnapshot input) {
        computeModeVectors();
        float rad = (float) Math.toRadians(groundAngle);

        if (currentState == PlayerState.BALANCE) {
            velX = 0; velY = 0; gSpeed = 0;
            if (input.leftPressed || input.rightPressed || input.spacePressed) {
                currentState = PlayerState.IDLE;
            } else {
                updateGroundSensors(input, true);
                return;
            }
        }

        // slope factor, not applied on the ceiling (SPG: Slope Physics)
        if (currentGravityMode != PhysicsMode.CEILING) {
            float slope;
            if (currentState == PlayerState.ROLLING) {
                boolean downhill = gSpeed * Math.sin(rad) < 0;
                slope = downhill ? SLOPE_ROLL_DOWN : SLOPE_ROLL_UP;
            } else {
                slope = SLOPE_GRAVITY;
            }
            gSpeed -= (float) Math.sin(rad) * slope;
        }

        applyGroundInput(input);

        velX = gSpeed * (float) Math.cos(rad);
        velY = -gSpeed * (float) Math.sin(rad);

        x += velX;
        y += velY;

        checkGroundObstacle();
        updatePushingState(input);

        updateGroundSensors(input, true);

        // too slow to stay on the ceiling: fall off
        if (currentGravityMode == PhysicsMode.CEILING && Math.abs(gSpeed) < FALL_THRESHOLD) {
            detachToAir();
        }
    }

    private void applyGroundInput(InputSnapshot input) {
        skidding = false;

        if (currentState == PlayerState.ROLLING) {
            if (gSpeed > 0) {
                gSpeed -= ROLL_FRICTION;
                if (input.leftPressed) gSpeed -= ROLL_BRAKE;
            } else if (gSpeed < 0) {
                gSpeed += ROLL_FRICTION;
                if (input.rightPressed) gSpeed += ROLL_BRAKE;
            }
        } else if (currentState != PlayerState.CROUCHING && currentState != PlayerState.LOOKING_UP) {
            if (input.leftPressed) {
                facingRight = false;
                if (gSpeed > 0) {
                    gSpeed -= DECELERATION;
                    skidding = gSpeed > FAST_RUN_THRESHOLD;
                } else {
                    gSpeed -= ACCELERATION;
                    if (gSpeed < -MAX_SPEED) gSpeed = -MAX_SPEED;
                }
            } else if (input.rightPressed) {
                facingRight = true;
                if (gSpeed < 0) {
                    gSpeed += DECELERATION;
                    skidding = -gSpeed > FAST_RUN_THRESHOLD;
                } else {
                    gSpeed += ACCELERATION;
                    if (gSpeed > MAX_SPEED) gSpeed = MAX_SPEED;
                }
            } else {
                if (gSpeed > 0) gSpeed = Math.max(0f, gSpeed - FRICTION);
                else gSpeed = Math.min(0f, gSpeed + FRICTION);
            }
        } else {
            gSpeed *= CROUCH_FRICTION;
        }

        gSpeed = Math.max(-ABS_MAX_SPEED, Math.min(ABS_MAX_SPEED, gSpeed));

        if (skidding && !wasSkidding) soundEmitter.playSound("skid");
        wasSkidding = skidding;
    }

    // ground sensors

    private void computeModeVectors() {
        switch (currentGravityMode) {
            case FLOOR: downX = 0; downY = 1; perpX = 1; perpY = 0; downDir = SensorDirection.DOWN; break;
            case RIGHT_WALL: downX = 1; downY = 0; perpX = 0; perpY = 1; downDir = SensorDirection.RIGHT; break;
            case CEILING: downX = 0; downY = -1; perpX = -1; perpY = 0; downDir = SensorDirection.UP; break;
            case LEFT_WALL: downX = -1; downY = 0; perpX = 0; perpY = -1; downDir = SensorDirection.LEFT; break;
        }
        axisVertical = (downDir == SensorDirection.DOWN || downDir == SensorDirection.UP);
        downSign = (downDir == SensorDirection.DOWN || downDir == SensorDirection.RIGHT) ? +1 : -1;
    }

    private SensorResult footSensor(int perpOffset) {
        int tipX = Math.round(x) + downX * currentRadiusY + perpX * perpOffset;
        int tipY = Math.round(y) + downY * currentRadiusY + perpY * perpOffset;
        // reach grows with speed, or a fast run into a curve can pass through it in one frame
        int lookUp = SENSOR_LOOK_UP + Math.round(Math.abs(gSpeed));
        return world.castSensor(tipX, tipY, downDir, lookUp, SENSOR_LOOK_DOWN);
    }

    // allowResnap: after a quadrant change the sensors are cast again with the new directions,
    // because on a curve the old ones can miss the surface
    private void updateGroundSensors(InputSnapshot input, boolean allowResnap) {
        computeModeVectors();
        PhysicsMode modeBefore = currentGravityMode;

        SensorResult a = footSensor(-currentRadiusX);
        SensorResult b = footSensor(+currentRadiusX);

        if (!a.found && !b.found) {
            // a failed resnap keeps the first result instead of detaching
            if (!allowResnap) return;
            detachToAir();
            return;
        }

        debugSensorLeftY = a.found ? a.surface : TileID.NO_SURFACE;
        debugSensorRightY = b.found ? b.surface : TileID.NO_SURFACE;

        boolean isMoving = Math.abs(gSpeed) > MOVING_THRESHOLD || input.leftPressed || input.rightPressed;
        if (currentGravityMode == PhysicsMode.FLOOR && !isMoving) {
            if (!a.found && !facingRight) { currentState = PlayerState.BALANCE; groundAngle = 0f; return; }
            if (!b.found && facingRight) { currentState = PlayerState.BALANCE; groundAngle = 0f; return; }
        }

        SensorResult pick = pickSurface(a, b, downSign);

        if (axisVertical) y = pick.surface - downSign * currentRadiusY;
        else x = pick.surface - downSign * currentRadiusY;

        groundAngle = pick.angle;
        if (Math.abs(groundAngle) < ANGLE_SNAP_EPSILON || Math.abs(groundAngle - 360f) < ANGLE_SNAP_EPSILON) groundAngle = 0f;

        updateMode();

        if (allowResnap && currentGravityMode != modeBefore) {
            updateGroundSensors(input, false);
        }
    }

    private void updateMode() {
        if (stillInQuadrant(groundAngle, currentGravityMode)) return;
        currentGravityMode = modeForAngle(groundAngle);
    }

    // the current quadrant is kept until the angle is 6° past its border, so the
    // mode doesn't flip every frame when the player stops right on a border
    private static boolean stillInQuadrant(float angle, PhysicsMode mode) {
        float a = ((angle % 360f) + 360f) % 360f;
        float h = QUADRANT_HYSTERESIS_DEG;
        switch (mode) {
            case FLOOR:       return a <= 45f + h || a >= 315f - h;
            case RIGHT_WALL:  return a >= 45f - h && a <= 135f + h;
            case CEILING:     return a >= 135f - h && a <= 225f + h;
            default:          return a >= 225f - h && a <= 315f + h; // LEFT_WALL
        }
    }

    private static PhysicsMode modeForAngle(float angle) {
        float a = ((angle % 360f) + 360f) % 360f;
        if (a <= 45f || a >= 315f) return PhysicsMode.FLOOR;
        else if (a < 135f) return PhysicsMode.RIGHT_WALL;
        else if (a <= 225f) return PhysicsMode.CEILING;
        else return PhysicsMode.LEFT_WALL;
    }

    private void detachToAir() {
        onGround = false;
        currentState = PlayerState.JUMPING;
    }

    // air

    private void airUpdate(InputSnapshot input) {
        skidding = false;
        pushing = false;

        velY += hitStun ? HURT_GRAVITY : GRAVITY;

        // air acceleration stops at MAX_SPEED but doesn't reduce a higher speed (SPG: Forces)
        if (input.leftPressed) {
            facingRight = false;
            if (velX > -MAX_SPEED) {
                velX -= AIR_ACCELERATION;
                if (velX < -MAX_SPEED) velX = -MAX_SPEED;
            }
        } else if (input.rightPressed) {
            facingRight = true;
            if (velX < MAX_SPEED) {
                velX += AIR_ACCELERATION;
                if (velX > MAX_SPEED) velX = MAX_SPEED;
            }
        }

        x += velX;
        y += velY;

        // landing first: checkWalls() can't tell a step from a wall and would zero velX,
        // which the landing uses as ground speed
        checkAirToGroundCollisions();
        if (!onGround) {
            checkWalls();
            checkCeilingBonk();
        }
    }

    private void checkAirToGroundCollisions() {
        if (velY < 0) return;

        int cx = Math.round(x), cy = Math.round(y);
        int tipY = cy + currentRadiusY;
        // reach grows with the fall speed, or a fast fall can pass through the ground
        int lookBack = SENSOR_LOOK_UP + Math.round(Math.abs(velY));
        SensorResult a = world.castSensor(cx - currentRadiusX, tipY, SensorDirection.DOWN, lookBack, SENSOR_LOOK_DOWN);
        SensorResult b = world.castSensor(cx + currentRadiusX, tipY, SensorDirection.DOWN, lookBack, SENSOR_LOOK_DOWN);

        if (!a.found && !b.found) return;

        SensorResult pick = pickSurface(a, b, +1);

        float feetY = y + currentRadiusY;
        if (feetY < pick.surface) return; // not landed yet

        // landing speed depends on the surface angle (SPG: Slope Physics)
        float rad = (float) Math.toRadians(pick.angle);
        float landingGSpeed;
        if (inAngleRange(pick.angle, LANDING_FLAT_LO, LANDING_FLAT_HI)) {
            landingGSpeed = velX;
        } else {
            float sinSign = Math.signum((float) Math.sin(rad));
            if (inAngleRange(pick.angle, LANDING_SLOPE_LO, LANDING_SLOPE_HI)) {
                landingGSpeed = velY * 0.5f * -sinSign;
            } else {
                landingGSpeed = velY * -sinSign;
            }
        }
        // too slow to stick to a ceiling
        if (modeForAngle(pick.angle) == PhysicsMode.CEILING && Math.abs(landingGSpeed) < FALL_THRESHOLD) return;

        onGround = true;
        hitStun = false;
        springLaunched = false;

        debugSensorLeftY = a.found ? a.surface : TileID.NO_SURFACE;
        debugSensorRightY = b.found ? b.surface : TileID.NO_SURFACE;

        groundAngle = pick.angle;
        currentGravityMode = modeForAngle(pick.angle);
        gSpeed = landingGSpeed;

        // standing radius before placing y, or the feet end up inside the ground
        currentState = (Math.abs(gSpeed) > MOVING_THRESHOLD) ? PlayerState.RUNNING : PlayerState.IDLE;
        updatePhysicsGeometry();
        y = pick.surface - currentRadiusY;
    }

    private void checkCeilingBonk() {
        if (velY >= 0) return;
        int cx = Math.round(x);
        int headY = Math.round(y) - currentRadiusY;
        int lookBack = SENSOR_LOOK_UP + Math.round(Math.abs(velY));
        SensorResult c = world.castSensor(cx, headY, SensorDirection.UP, lookBack, SENSOR_LOOK_DOWN);
        if (c.found && headY <= c.surface) {
            y = c.surface + currentRadiusY;
            velY = 0f;
        }
    }

    private void checkWalls() {
        int cx = Math.round(x), cy = Math.round(y);
        int lookBack = Math.round(Math.abs(velX));
        // two probes, near the head and near the feet
        int headY = cy - currentRadiusY + WALL_PROBE_INSET;
        int feetY = cy + currentRadiusY - WALL_PROBE_INSET;
        if (velX > 0) {
            SensorResult r = world.castSensor(cx, headY, SensorDirection.RIGHT, lookBack, PUSH_RADIUS + 2);
            if (!r.found) r = world.castSensor(cx, feetY, SensorDirection.RIGHT, lookBack, PUSH_RADIUS + 2);
            if (r.found && r.surface <= cx + PUSH_RADIUS) {
                x = r.surface - PUSH_RADIUS;
                velX = 0; gSpeed = 0;
            }
        } else if (velX < 0) {
            SensorResult l = world.castSensor(cx, headY, SensorDirection.LEFT, lookBack, PUSH_RADIUS + 2);
            if (!l.found) l = world.castSensor(cx, feetY, SensorDirection.LEFT, lookBack, PUSH_RADIUS + 2);
            if (l.found && l.surface >= cx - PUSH_RADIUS) {
                x = l.surface + PUSH_RADIUS;
                velX = 0; gSpeed = 0;
            }
        }
    }

    // stops the player against an obstacle ahead, in any quadrant
    private void checkGroundObstacle() {
        if (gSpeed == 0f) return;

        int sign = (int) Math.signum(gSpeed);
        int travelPerpX = perpX * sign;
        int travelPerpY = perpY * sign;
        SensorDirection dir = (travelPerpX > 0) ? SensorDirection.RIGHT
                            : (travelPerpX < 0) ? SensorDirection.LEFT
                            : (travelPerpY > 0) ? SensorDirection.DOWN
                            : SensorDirection.UP;
        boolean horizontal = (dir == SensorDirection.LEFT || dir == SensorDirection.RIGHT);
        int travelSign = (dir == SensorDirection.DOWN || dir == SensorDirection.RIGHT) ? +1 : -1;

        int cx = Math.round(x), cy = Math.round(y);

        // probes near the feet and the head, moved inward so they don't hit the ground we stand on
        int reach = currentRadiusY - WALL_PROBE_INSET;
        int feetX = cx + downX * reach, feetY = cy + downY * reach;
        int headX = cx - downX * reach, headY = cy - downY * reach;

        if (checkObstacleAt(feetX, feetY, dir, horizontal, travelSign)) return;
        checkObstacleAt(headX, headY, dir, horizontal, travelSign);
    }

    /** One probe of checkGroundObstacle(). Returns true (and stops the player) if it hit a wall. */
    private boolean checkObstacleAt(int tipX, int tipY, SensorDirection dir,
                                     boolean horizontal, int travelSign) {
        int axisPos = horizontal ? tipX : tipY;

        SensorResult r = world.castSensor(tipX, tipY, dir, 0, PUSH_RADIUS + 2);
        if (!r.found || travelSign * r.surface > travelSign * axisPos + PUSH_RADIUS) return false;

        // slopes and loops: a similar angle means the surface just continues.
        // Loop tiles are AIR in the map, the circle is a LoopRegion.
        int probeX = horizontal ? r.surface + travelSign : tipX;
        int probeY = horizontal ? tipY : r.surface + travelSign;
        int hitTileID = world.getTileIdAt(probeX, probeY);
        boolean isCurve = world.isSlope(hitTileID) || hitTileID == TileID.AIR;

        if (isCurve && angleDiff(r.angle, groundAngle) <= OBSTACLE_ANGLE_THRESHOLD) return false;

        // block tiles have angle 0 on every face, so check the height instead:
        // within a tile of the feet it's a step, higher up it's a wall
        int currentFootAxis = horizontal ? Math.round(y) + downY * currentRadiusY
                                          : Math.round(x) + downX * currentRadiusY;
        int aheadX = horizontal ? r.surface + travelSign * 2 : currentFootAxis;
        int aheadY = horizontal ? currentFootAxis : r.surface + travelSign * 2;
        SensorResult ahead = world.castSensor(aheadX, aheadY, downDir, WALL_TOP_SEARCH, SENSOR_LOOK_DOWN);
        if (ahead.found && Math.abs(ahead.surface - currentFootAxis) <= GameConstants.TILE_SIZE) return false;

        int newAxisPos = r.surface - travelSign * PUSH_RADIUS;
        if (horizontal) x = newAxisPos; else y = newAxisPos;
        velX = 0; velY = 0; gSpeed = 0;
        return true;
    }

    // pushing pose: stopped on the floor, holding a direction into a wall
    private void updatePushingState(InputSnapshot input) {
        pushing = false;
        if (currentGravityMode != PhysicsMode.FLOOR || Math.abs(gSpeed) > MOVING_THRESHOLD) return;

        boolean pressingForward = facingRight ? input.rightPressed : input.leftPressed;
        if (!pressingForward) return;

        SensorDirection dir = facingRight ? SensorDirection.RIGHT : SensorDirection.LEFT;
        int sign = facingRight ? 1 : -1;
        int cx = Math.round(x), cy = Math.round(y);

        SensorResult r = world.castSensor(cx, cy, dir, 0, PUSH_RADIUS + 2);
        pushing = r.found && sign * r.surface <= sign * cx + PUSH_RADIUS + 2;
    }

    // state

    private void updatePhysicsGeometry() {
        boolean isCompact = (currentState == PlayerState.ROLLING
                          || currentState == PlayerState.JUMPING);
        currentRadiusX = isCompact ? ROLL_RADIUS_X : BASE_RADIUS_X;
        currentRadiusY = isCompact ? ROLL_RADIUS_Y : BASE_RADIUS_Y;
    }

    private void updateActionState(InputSnapshot input) {
        if (onGround) {
            if (currentState != PlayerState.ROLLING && currentState != PlayerState.BALANCE) {
                currentState = (Math.abs(gSpeed) > MOVING_THRESHOLD) ? PlayerState.RUNNING : PlayerState.IDLE;
            }

            if (input.downPressed) {
                if (currentState != PlayerState.ROLLING) {
                    currentState = (Math.abs(gSpeed) > ROLL_SPEED_THRESHOLD) ? PlayerState.ROLLING : PlayerState.CROUCHING;
                }
            } else if (input.upPressed && Math.abs(gSpeed) < MOVING_THRESHOLD
                    && currentState != PlayerState.ROLLING) {
                currentState = PlayerState.LOOKING_UP;
            }

            if (currentState == PlayerState.ROLLING && Math.abs(gSpeed) < ROLL_SPEED_THRESHOLD) {
                currentState = PlayerState.IDLE;
            }
        } else {
            if (currentState == PlayerState.CROUCHING || currentState == PlayerState.LOOKING_UP)
                currentState = PlayerState.JUMPING;
            if (velY > 0 && currentState != PlayerState.ROLLING && currentState != PlayerState.JUMPING)
                currentState = PlayerState.JUMPING;
        }
    }

    // takes the sensor that hits first and uses only its angle; averaging the two would
    // give a wrong angle when the player stands across two different tiles
    private SensorResult pickSurface(SensorResult a, SensorResult b, int downSign) {
        if (a.found && b.found) return (downSign * a.surface <= downSign * b.surface) ? a : b;
        return a.found ? a : b;
    }

    /** True if angle is within [lo, hi], wrapping through 0/360 when lo > hi. */
    private static boolean inAngleRange(float angle, float lo, float hi) {
        return (lo <= hi) ? (angle >= lo && angle <= hi) : (angle >= lo || angle <= hi);
    }

    /** Smallest distance between two angles, 0-180. */
    private static float angleDiff(float a, float b) {
        float d = Math.abs(a - b) % 360f;
        return d > 180f ? 360f - d : d;
    }

    // damage (SPG: Getting Hit)

    // with rings: lose them, knockback and a short invulnerability; without rings: die
    @Override
    public void takeDamage() {
        if (invulnerableTimer > 0) return;

        if (world.getRingCount() > 0) {
            world.loseRings();
            invulnerableTimer = INVULNERABILITY_FRAMES;
            hitStun = true;

            float knockTangent = facingRight ? -HURT_KNOCKBACK_X : HURT_KNOCKBACK_X;
            if (onGround) {
                float rad = (float) Math.toRadians(groundAngle);
                velX = knockTangent * (float) Math.cos(rad) + HURT_KNOCKBACK_Y * (float) Math.sin(rad);
                velY = -knockTangent * (float) Math.sin(rad) + HURT_KNOCKBACK_Y * (float) Math.cos(rad);
            } else {
                velX = knockTangent;
                velY = HURT_KNOCKBACK_Y;
            }
            onGround = false;
            currentState = PlayerState.JUMPING;
        } else {
            world.killPlayer();
        }
    }

    public boolean isHitStun() { return hitStun; }

    @Override public void reachGoal() { world.reachGoal(); }

    // spring: straight up, whatever the player was doing
    @Override
    public void launch(float velocityY) {
        velY = velocityY;
        velX = 0f;
        onGround = false;
        canJump = false;
        currentState = PlayerState.JUMPING;
        currentGravityMode = PhysicsMode.FLOOR;
        bounceTimer = BOUNCE_POSE_FRAMES;
        springLaunched = true;
    }

    public boolean isBounced() { return bounceTimer > 0; }

    @Override public float getVelocityY() { return velY; }

    // small jump after defeating an enemy or touching a spike; on the ground it
    // follows the surface normal, so inside a loop it doesn't push into the wall
    @Override
    public void bounce() {
        float bounceStrength = JUMP_STRENGTH * ENEMY_BOUNCE_FACTOR;
        if (onGround) {
            float rad = (float) Math.toRadians(groundAngle);
            velX = gSpeed * (float) Math.cos(rad) + bounceStrength * (float) Math.sin(rad);
            velY = -gSpeed * (float) Math.sin(rad) + bounceStrength * (float) Math.cos(rad);
        } else {
            velY = bounceStrength;
        }
        onGround = false;
        currentState = PlayerState.JUMPING;
    }

    // death fall: a jump upward, then gravity takes the body off screen
    public void startDeathPose() {
        dying = true;
        onGround = false; // otherwise PlayerRenderer keeps smoothing y as if on the ground
        velX = 0f;
        velY = DEATH_LAUNCH_VELOCITY;
    }
    @Override public boolean isDying() { return dying; }

    // getters

    @Override public float getX() { return x; }
    @Override public float getY() { return y; }
    @Override public float getVelocityX() { return velX; }
    @Override public int getCurrentRadiusY() { return currentRadiusY; }
    @Override public boolean isLookingUp() { return currentState == PlayerState.LOOKING_UP; }
    @Override public boolean isCurlingUp() { return currentState == PlayerState.CROUCHING; }

    @Override public void addRing() { world.addRing(); }

    public float getGroundAngle() { return groundAngle; }
    public PlayerState getCurrentState() { return currentState; }
    public PhysicsMode getGravityMode() { return currentGravityMode; }
    public int getHitboxRadiusX() { return HITBOX_RADIUS_X; }
    public int getHitboxRadiusY() { return HITBOX_RADIUS_Y; }
    public boolean isFacingRight() { return facingRight; }
    public int getCurrentRadiusX() { return currentRadiusX; }
    public float getGSpeed() { return gSpeed; }
    public float getFastRunThreshold() { return FAST_RUN_THRESHOLD; }
    public int getIdleTimer() { return idleTimer; }
    public boolean isOnGround() { return onGround; }
    public boolean isSkidding() { return skidding; }
    public boolean isPushing() { return pushing; }

    public int getDebugLeftSensorY() { return debugSensorLeftY; }
    public int getDebugRightSensorY() { return debugSensorRightY; }
}
