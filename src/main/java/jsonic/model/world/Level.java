package jsonic.model.world;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import jsonic.model.audio.IAudioPlayer;
import jsonic.model.audio.ISoundEmitter;
import jsonic.model.enemy.BuzzBomber;
import jsonic.model.enemy.Chopper;
import jsonic.model.enemy.Enemy;
import jsonic.model.enemy.Motobug;
import jsonic.model.entity.Player;
import jsonic.model.input.InputSnapshot;
import jsonic.model.item.BridgeLog;
import jsonic.model.item.BridgePost;
import jsonic.model.item.FlowerPurple;
import jsonic.model.item.FlowerYellow;
import jsonic.model.item.Goal;
import jsonic.model.item.Item;
import jsonic.model.item.Ring;
import jsonic.model.item.Rock;
import jsonic.model.item.ScatteredRing;
import jsonic.model.item.Spike;
import jsonic.model.item.Spring;
import jsonic.model.physics.IPhysicsWorld;
import jsonic.model.physics.LoopRegion;
import jsonic.model.tile.TileID;
import jsonic.model.tile.TileMap;
import jsonic.model.tile.TileType;
import jsonic.utils.GameConstants;
import jsonic.utils.LevelConfig;

/**
 * A game level: map, player, items and enemies. Updates the game every frame
 * and gives the Player access to the world through IPhysicsWorld.
 */
public class Level implements IPhysicsWorld, ISoundEmitter {

    private final TileMap tileMap;
    private final Player player;
    private final LevelConfig config;
    private final IAudioPlayer audio;
    private final List<Item> items = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();

    // partial arcs (ARC_A/ARC_B markers), always solid
    private final List<LoopRegion> arcs = new ArrayList<>();

    // A full loop is made of two halves and only one is solid at a time:
    // right goes from the floor to the ceiling, left from the ceiling to the floor.
    // The active half changes when the player crosses 180° on the ground, see updateLoopSwitches().
    private static final float SWITCH_MARGIN_DEG = 12f; // overlap of the two halves near the top
    private static final class FullLoop {
        final LoopRegion right;
        final LoopRegion left;
        boolean rightActive = true;
        float prevAngle;
        boolean hasPrevAngle = false;

        FullLoop(LoopRegion right, LoopRegion left) {
            this.right = right;
            this.left = left;
        }

        LoopRegion active() { return rightActive ? right : left; }
        boolean containsPoint(float px, float py) { return right.containsPoint(px, py); }
    }
    private final List<FullLoop> fullLoops = new ArrayList<>();

    private int ringCount = 0;
    private int score = 0;
    private int timeFrames = 0;

    // scoring as in Sonic 1 (see the tesina for the source)
    private static final int RING_BONUS_PER_RING = 100; // only at the goal

    // enemies defeated without landing: 100, 200, 500, then 1000 up to the 15th, 10000 from the 16th
    private static final int[] ENEMY_COMBO_POINTS = {100, 200, 500, 1000};
    private static final int ENEMY_COMBO_MEGA_COUNT = 16;
    private static final int ENEMY_COMBO_MEGA_POINTS = 10000;
    private int enemyComboCount = 0;
    private boolean wasOnGroundForCombo = true;

    // time bonus in 15 second steps, 0 from 5:00
    private static final int[] TIME_BONUS_TABLE = {
        50000, 50000, 10000, 5000,  // 0:00-0:59
         4000,  4000,  3000, 3000,  // 1:00-1:59
         2000,  2000,  2000, 2000,  // 2:00-2:59
         1000,  1000,  1000, 1000,  // 3:00-3:59
          500,   500,   500,  500,  // 4:00-4:59
    };

    // bonuses shown on the results screen
    private int lastTimeBonus = 0;
    private int lastRingBonus = 0;

    private static final int STARTING_LIVES = 3;
    private int lives = STARTING_LIVES;
    private boolean gameOver = false;

    // while dying the level is frozen and the player falls off screen;
    // DEATH_MAX_FRAMES ends the fall anyway
    private static final int DEATH_MAX_FRAMES = 180; // 3s
    private static final float DEATH_FALL_MARGIN = GameConstants.SCREEN_HEIGHT;
    private int deathTimer = 0;
    private float deathStartY = 0f;
    private boolean pendingGameOver = false; // applied when the death fall ends
    private boolean timeOver = false;

    // true for one frame after a respawn, so the camera jumps to the player
    private boolean justRespawned = false;

    private Goal goal;

    public Level(LevelConfig config, IAudioPlayer audio) {
        this.config = config;
        this.audio = audio;
        this.tileMap = new TileMap(config.mapCsvPath);
        this.player = new Player(this, this, config.startCol, config.startRow);
        loadLevel();
    }

    // loading

    /** Creates items, enemies, loops and bridges from the marker tiles of the map. */
    private void loadLevel() {
        audio.playMusic(config.musicPath);

        items.clear();
        enemies.clear();
        arcs.clear();
        fullLoops.clear();

        for (int row = 0; row < GameConstants.MAX_WORLD_ROW; row++) {
            for (int col = 0; col < GameConstants.MAX_WORLD_COL; col++) {
                int tileID = tileMap.getTileAt(col, row);

                if (tileID == TileID.ROCK_SPAWN) {
                    spawnSolidObstacle(new Rock(), col, row);
                    continue;
                }
                if (tileID == TileID.SPIKE_SPAWN) {
                    spawnSolidObstacle(new Spike(), col, row);
                    continue;
                }

                Item spawnedItem = switch (tileID) {
                    case TileID.RING_SPAWN -> new Ring();
                    case TileID.GOAL_SPAWN -> new Goal(this);
                    case TileID.FLOWER_YELLOW_SPAWN -> new FlowerYellow();
                    case TileID.FLOWER_PURPLE_A_SPAWN -> new FlowerPurple(false);
                    case TileID.FLOWER_PURPLE_B_SPAWN -> new FlowerPurple(true);
                    case TileID.SPRING_YELLOW_SPAWN -> new Spring(this);
                    default -> null;
                };
                if (spawnedItem != null) {
                    spawnedItem.worldX = col * GameConstants.TILE_SIZE;
                    spawnedItem.worldY = row * GameConstants.TILE_SIZE;
                    // flowers look a couple of pixels too high otherwise
                    if (spawnedItem instanceof FlowerYellow || spawnedItem instanceof FlowerPurple) {
                        spawnedItem.worldY += 2;
                    }
                    items.add(spawnedItem);
                    if (spawnedItem instanceof Goal g) goal = g;
                    tileMap.setTileAt(col, row, TileID.AIR);
                    continue;
                }

                Enemy spawnedEnemy = switch (tileID) {
                    case TileID.ENEMY_MOTOBUG_SPAWN -> new Motobug();
                    case TileID.ENEMY_BUZZBOMBER_SPAWN -> new BuzzBomber();
                    case TileID.ENEMY_CHOPPER_SPAWN -> new Chopper();
                    default -> null;
                };
                if (spawnedEnemy != null) {
                    spawnedEnemy.worldX = col * GameConstants.TILE_SIZE;
                    spawnedEnemy.worldY = row * GameConstants.TILE_SIZE;
                    enemies.add(spawnedEnemy);
                    tileMap.setTileAt(col, row, TileID.AIR);
                }
            }
        }

        loadLoopsFromMap();
        loadBridgesFromMap();
    }

    /** Adds Rock or Spike and marks the tiles under its solidArea as FULL, so the player stops against it. */
    private void spawnSolidObstacle(Item item, int col, int row) {
        item.worldX = col * GameConstants.TILE_SIZE;
        item.worldY = row * GameConstants.TILE_SIZE;
        items.add(item);

        int ts = GameConstants.TILE_SIZE;
        int startCol = col + Math.floorDiv(item.solidArea.x, ts);
        int startRow = row + Math.floorDiv(item.solidArea.y, ts);
        int tilesWide = item.solidArea.width / ts;
        int tilesTall = item.solidArea.height / ts;
        for (int r = startRow; r < startRow + tilesTall; r++) {
            for (int c = startCol; c < startCol + tilesWide; c++) {
                tileMap.setTileAt(c, r, TileID.FULL);
            }
        }
    }

    /**
     * Builds loops and arcs from the marker tiles: LOOP_CENTER is the centre, LOOP_BOTTOM
     * (same column) gives the radius, LOOP_ARC_A/B are the ends of a partial arc.
     * A centre with an ARC_A/ARC_B pair becomes a partial arc, otherwise a full loop.
     * Angles: below = 0°, right = 90°, above = 180°, left = 270°.
     */
    private void loadLoopsFromMap() {
        List<int[]> centers = new ArrayList<>();
        List<int[]> bottoms = new ArrayList<>();
        List<int[]> arcAs = new ArrayList<>();
        List<int[]> arcBs = new ArrayList<>();

        for (int row = 0; row < GameConstants.MAX_WORLD_ROW; row++) {
            for (int col = 0; col < GameConstants.MAX_WORLD_COL; col++) {
                int id = tileMap.getTileAt(col, row);
                switch (id) {
                    case TileID.LOOP_CENTER: centers.add(new int[]{col, row}); break;
                    case TileID.LOOP_BOTTOM: bottoms.add(new int[]{col, row}); break;
                    case TileID.LOOP_ARC_A: arcAs.add(new int[]{col, row}); break;
                    case TileID.LOOP_ARC_B: arcBs.add(new int[]{col, row}); break;
                    default: break;
                }
            }
        }

        // The markers become air. LOOP_BOTTOM becomes a THREE_FOUR tile, lower than the circle,
        // so it never wins over it: it only catches the player if the circle finds nothing.
        for (int[] c : centers) tileMap.setTileAt(c[0], c[1], TileID.AIR);
        for (int[] b : bottoms) tileMap.setTileAt(b[0], b[1], TileID.THREE_FOUR);
        for (int[] a : arcAs) tileMap.setTileAt(a[0], a[1], TileID.AIR);
        for (int[] b : arcBs) tileMap.setTileAt(b[0], b[1], TileID.AIR);

        for (int[] center : centers) {
            int cc = center[0], cr = center[1];

            // centre in world pixels: top-left corner of the LOOP_CENTER tile
            float cx = cc * GameConstants.TILE_SIZE;
            float cy = cr * GameConstants.TILE_SIZE;

            float radius = -1f;
            for (int[] bottom : bottoms) {
                if (bottom[0] == cc) {
                    radius = Math.abs(bottom[1] - cr) * (float) GameConstants.TILE_SIZE;
                    break;
                }
            }
            if (radius <= 0f) {
                System.err.println("Level: LOOP_CENTER col=" + cc + " row=" + cr
                    + " has no LOOP_BOTTOM in the same column, skipped.");
                continue;
            }

            // an arc marker belongs to the centre closest to it
            int[] nearestA = findNearest(arcAs, cc, cr);
            int[] nearestB = findNearest(arcBs, cc, cr);

            if (nearestA != null && nearestB != null
                    && isClosestCenter(nearestA, centers, cc, cr) && isClosestCenter(nearestB, centers, cc, cr)) {
                float angleA = tileAngle(nearestA[0], nearestA[1], cc, cr);
                float angleB = tileAngle(nearestB[0], nearestB[1], cc, cr);
                arcs.add(new LoopRegion(cx, cy, radius, angleA, angleB));
            } else {
                // The halves overlap by SWITCH_MARGIN_DEG near the top: without it the active half
                // stops finding ground right at 180°, before updateLoopSwitches() can switch.
                LoopRegion right = new LoopRegion(cx, cy, radius, 0f, 180f + SWITCH_MARGIN_DEG);
                LoopRegion left = new LoopRegion(cx, cy, radius, 180f - SWITCH_MARGIN_DEG, 360f);
                fullLoops.add(new FullLoop(right, left));
            }
        }
    }

    /** Fills each BRIDGE_LEFT_POST / BRIDGE_RIGHT_POST pair on a row with a bridge. */
    private void loadBridgesFromMap() {
        for (int row = 0; row < GameConstants.MAX_WORLD_ROW; row++) {
            int leftCol = -1;
            for (int col = 0; col < GameConstants.MAX_WORLD_COL; col++) {
                int tileID = tileMap.getTileAt(col, row);
                if (tileID == TileID.BRIDGE_LEFT_POST) {
                    leftCol = col;
                } else if (tileID == TileID.BRIDGE_RIGHT_POST && leftCol >= 0) {
                    spawnBridge(leftCol, col, row);
                    tileMap.setTileAt(leftCol, row, TileID.AIR);
                    tileMap.setTileAt(col, row, TileID.AIR);
                    leftCol = -1;
                }
            }
        }
    }

    // posts on the marker row; the walkable row below is FULL ground, the logs only bend graphically
    private void spawnBridge(int leftCol, int rightCol, int row) {
        int postY = row * GameConstants.TILE_SIZE;
        int logRow = row + 1;
        int logY = logRow * GameConstants.TILE_SIZE;

        BridgePost left = new BridgePost(false);
        left.worldX = leftCol * GameConstants.TILE_SIZE;
        left.worldY = postY;
        items.add(left);

        for (int col = leftCol; col <= rightCol; col++) {
            tileMap.setTileAt(col, logRow, TileID.FULL);
        }
        for (int col = leftCol + 1; col < rightCol; col++) {
            items.add(new BridgeLog(player, col * GameConstants.TILE_SIZE, logY));
        }

        BridgePost right = new BridgePost(true);
        right.worldX = rightCol * GameConstants.TILE_SIZE;
        right.worldY = postY;
        items.add(right);
    }

    /** The tile in the list closest to (refCol, refRow), or null if the list is empty. */
    private static int[] findNearest(List<int[]> tiles, int refCol, int refRow) {
        int[] best = null;
        int bestDist = Integer.MAX_VALUE;
        for (int[] t : tiles) {
            int dist = distSqTiles(t, refCol, refRow);
            if (dist < bestDist) { bestDist = dist; best = t; }
        }
        return best;
    }

    /** True if no other centre is closer to the marker than (refCol, refRow). */
    private static boolean isClosestCenter(int[] marker, List<int[]> centers, int refCol, int refRow) {
        int distToRef = distSqTiles(marker, refCol, refRow);
        for (int[] c : centers) {
            if (c[0] == refCol && c[1] == refRow) continue;
            if (distSqTiles(marker, c[0], c[1]) < distToRef) return false;
        }
        return true;
    }

    private static int distSqTiles(int[] tile, int col, int row) {
        int dc = tile[0] - col, dr = tile[1] - row;
        return dc * dc + dr * dr;
    }

    /** Angle of tile (col, row) seen from the centre: below = 0°, right = 90°, above = 180°, left = 270°. */
    private static float tileAngle(int col, int row, int refCol, int refRow) {
        float dx = col - refCol;
        float dy = row - refRow;
        float angle = (float) Math.toDegrees(Math.atan2(dx, dy));
        return (angle < 0f) ? angle + 360f : angle;
    }

    // update

    public void update(InputSnapshot input) {
        if (deathTimer > 0) {
            deathTimer--;
            player.update(input); // only the death fall
            boolean fellOffScreen = player.getY() > deathStartY + DEATH_FALL_MARGIN;
            if (fellOffScreen || deathTimer == 0) {
                deathTimer = 0;
                if (pendingGameOver) { gameOver = true; pendingGameOver = false; }
                else { restartAct(); }
            }
            return;
        }

        timeFrames++;
        if (timeFrames >= GameConstants.TIME_LIMIT_FRAMES) {
            timeOver = true;
            killPlayer();
            return;
        }

        items.removeIf(item -> item.pendingDelete);
        for (Item item : items) item.update();

        enemies.removeIf(enemy -> enemy.defeated);
        for (Enemy enemy : enemies) enemy.update(this);

        player.update(input);

        // falling into a pit
        if (player.getY() > GameConstants.WORLD_HEIGHT) {
            killPlayer();
            return;
        }

        updateLoopSwitches();
        updateEnemyCombo();
        checkItemCollisions();
        checkEnemyCollisions();
    }

    private Rectangle playerHitbox(int radiusY) {
        return new Rectangle(
            (int) player.getX() - player.getHitboxRadiusX(),
            (int) player.getY() - radiusY,
            player.getHitboxRadiusX() * 2,
            radiusY * 2);
    }

    private static Rectangle worldArea(int worldX, int worldY, Rectangle solidArea) {
        return new Rectangle(worldX + solidArea.x, worldY + solidArea.y, solidArea.width, solidArea.height);
    }

    private void checkItemCollisions() {
        Rectangle hitbox = playerHitbox(player.getHitboxRadiusY());
        // Spike and Spring use the ground radius instead, or a player standing on them would not
        // touch them; +2 because intersects() ignores rectangles that only share an edge
        Rectangle landingHitbox = playerHitbox(player.getCurrentRadiusY() + 2);

        // copy of the list: onCollision() can add ScatteredRings to it
        for (Item item : new ArrayList<>(items)) {
            if (item.isCollected) continue;
            Rectangle itemArea = worldArea(item.worldX, item.worldY, item.solidArea);
            if (!(item.requireLandingFromAbove ? landingHitbox : hitbox).intersects(itemArea)) continue;

            if (item.requireLandingFromAbove) {
                // falling on it or standing on it
                float itemCenterY = itemArea.y + itemArea.height / 2f;
                boolean fromAbove = player.getY() < itemCenterY
                    && (player.isOnGround() || player.getVelocityY() > 0);
                if (!fromAbove) continue;
            }

            item.onCollision(player);
            if (justRespawned || gameOver) return;
        }
    }

    // a curled player (jumping or rolling) defeats the enemy, otherwise the player is hurt;
    // during hitStun the player is in the JUMPING state but doesn't defeat enemies
    private void checkEnemyCollisions() {
        Rectangle hitbox = playerHitbox(player.getHitboxRadiusY());

        for (Enemy enemy : enemies) {
            if (enemy.defeated) continue;
            if (!hitbox.intersects(worldArea(enemy.worldX, enemy.worldY, enemy.solidArea))) continue;

            Player.PlayerState state = player.getCurrentState();
            boolean curled = state == Player.PlayerState.ROLLING || state == Player.PlayerState.JUMPING;

            if (curled && !player.isHitStun()) {
                enemy.defeated = true;
                score += enemyComboPoints();
                enemyComboCount++;
                player.bounce();
                audio.playSfx("enemy_destroy");
            } else {
                player.takeDamage();
            }

            if (justRespawned || gameOver) return;
        }
    }

    /** Points for the next enemy of the current chain. */
    private int enemyComboPoints() {
        if (enemyComboCount + 1 >= ENEMY_COMBO_MEGA_COUNT) return ENEMY_COMBO_MEGA_POINTS;
        int index = Math.min(enemyComboCount, ENEMY_COMBO_POINTS.length - 1);
        return ENEMY_COMBO_POINTS[index];
    }

    /** The chain restarts when the player lands. */
    private void updateEnemyCombo() {
        boolean onGround = player.isOnGround();
        if (onGround && !wasOnGroundForCombo) enemyComboCount = 0;
        wasOnGroundForCombo = onGround;
    }

    // restart and death

    /** Restarts the act after a death. Score, lives and timer are kept. */
    public void restartAct() {
        ringCount = 0;
        justRespawned = true;
        deathTimer = 0;
        pendingGameOver = false;
        gameOver = false;
        timeOver = false;
        tileMap.reload();
        loadLevel();
        player.reset();
    }

    /** "Riavvia" in the pause menu: also resets score, lives and timer. */
    public void restartLevel() {
        score = 0;
        lives = STARTING_LIVES;
        timeFrames = 0;
        restartAct();
    }

    /**
     * Starts the death fall. Whether it ends in a respawn or a game over is decided here
     * and applied in update() when the fall ends. A time over always ends the game.
     */
    @Override
    public void killPlayer() {
        if (gameOver || deathTimer > 0) return; // already dead
        lives--;
        boolean outOfLives = lives <= 0;
        if (outOfLives) lives = 0;
        pendingGameOver = outOfLives || timeOver;
        deathStartY = player.getY();
        player.startDeathPose();
        deathTimer = DEATH_MAX_FRAMES;
        audio.playSfx("death");
        if (pendingGameOver) audio.stopMusic();
    }

    // debug

    public void toggleDebug() { tileMap.toggleDebugMode(); }

    // getters

    public Player getPlayer() { return player; }
    public List<Item> getItems() { return items; }
    public List<Enemy> getEnemies() { return enemies; }
    public TileMap getTileMap() { return tileMap; }
    @Override
    public int getRingCount() { return ringCount; }
    @Override
    public int getPlayerX() { return (int) player.getX(); }
    public int getLives() { return lives; }
    public boolean isGameOver() { return gameOver; }
    public boolean isTimeOver() { return timeOver; }
    public boolean isGoalReached() { return goal != null && goal.isAnimationDone(); }
    public int getScore() { return score; }
    public int getTimeFrames() { return timeFrames; }
    public int getLastTimeBonus() { return lastTimeBonus; }
    public int getLastRingBonus() { return lastRingBonus; }
    public LevelConfig getConfig() { return config; }

    /** Returns the post-respawn flag and clears it. */
    public boolean consumeJustRespawned() {
        boolean wasJustRespawned = justRespawned;
        justRespawned = false;
        return wasJustRespawned;
    }

    /** The loop geometry that is solid right now: the arcs and the active half of each full loop. */
    public List<LoopRegion> getLoops() {
        List<LoopRegion> all = new ArrayList<>(arcs);
        for (FullLoop fl : fullLoops) all.add(fl.active());
        return all;
    }

    // IPhysicsWorld

    @Override
    public int getWorldWidth() {
        return config.worldWidth;
    }

    @Override
    public int getTileIdAt(int worldX, int worldY) {
        return tileMap.getTileIdAt(worldX, worldY);
    }

    @Override
    public SensorResult castSensor(int tipX, int tipY, SensorDirection dir,
                                   int lookBack, int lookFwd) {
        SensorResult best = tileMap.castSensor(tipX, tipY, dir, lookBack, lookFwd);

        // loops count only while the player is inside their circle
        float px = player.getX(), py = player.getY();
        for (LoopRegion loop : arcs) {
            if (!loop.containsPoint(px, py)) continue;
            SensorResult hit = loop.castSensor(tipX, tipY, dir, lookBack, lookFwd);
            best = nearer(best, hit, dir);
        }
        for (FullLoop fl : fullLoops) {
            if (!fl.containsPoint(px, py)) continue;
            SensorResult hit = fl.active().castSensor(tipX, tipY, dir, lookBack, lookFwd);
            best = nearer(best, hit, dir);
        }
        return best;
    }

    // Switches the active half of each full loop when the angle crosses 180° between two
    // grounded frames. Checking only "angle < 180" would also switch at the bottom,
    // where the angle goes from 360° back to 0° at the end of a lap.
    private void updateLoopSwitches() {
        float px = player.getX(), py = player.getY();
        boolean grounded = player.isOnGround();
        float angle = ((player.getGroundAngle() % 360f) + 360f) % 360f;
        for (FullLoop fl : fullLoops) {
            if (!fl.containsPoint(px, py)) {
                fl.hasPrevAngle = false;
                continue;
            }
            if (!grounded) continue;

            if (!fl.hasPrevAngle) {
                // entering the loop: pick the half the entry ramp leads to
                fl.rightActive = angle < 180f;
            } else {
                // shortest step from the previous angle, so 359° -> 1° is a step of 2°
                float delta = ((angle - fl.prevAngle + 540f) % 360f) - 180f;
                float unwrapped = fl.prevAngle + delta;
                float lo = Math.min(fl.prevAngle, unwrapped), hi = Math.max(fl.prevAngle, unwrapped);
                if (lo <= 180f && hi >= 180f) fl.rightActive = !fl.rightActive;
            }
            fl.prevAngle = angle;
            fl.hasPrevAngle = true;
        }
    }

    /** The result hit first along dir. */
    private static SensorResult nearer(SensorResult a, SensorResult b, SensorDirection dir) {
        if (!a.found) return b;
        if (!b.found) return a;
        int sign = (dir == SensorDirection.DOWN || dir == SensorDirection.RIGHT) ? +1 : -1;
        return (sign * a.surface <= sign * b.surface) ? a : b;
    }

    @Override
    public boolean isSlope(int tileID) {
        return TileType.isSlope(tileID);
    }

    @Override
    public void addRing() {
        ringCount++;
        audio.playSfx("ring");
    }

    @Override
    public void loseRings() {
        scatterRings(ringCount);
        ringCount = 0;
        audio.playSfx("ring_loss");
    }

    private static final int SCATTER_MAX_RINGS = 32; // as in the SPG (Ring Loss)
    private static final float SCATTER_SPEED = 5f * GameConstants.SCALE;

    /** Throws up to SCATTER_MAX_RINGS rings around the player, evenly spaced. */
    private void scatterRings(int count) {
        int n = Math.min(count, SCATTER_MAX_RINGS);
        if (n <= 0) return;

        int px = (int) player.getX();
        int py = (int) player.getY();

        for (int i = 0; i < n; i++) {
            double angle = i * (2 * Math.PI / n);
            float vx = (float) (Math.cos(angle) * SCATTER_SPEED);
            float vy = (float) (-Math.sin(angle) * SCATTER_SPEED); // screen y points down
            items.add(new ScatteredRing(this, px, py, vx, vy));
        }
    }

    // bonuses are added when the goal is touched; isGoalReached() waits for its animation
    @Override
    public void reachGoal() {
        lastTimeBonus = timeBonus();
        lastRingBonus = ringCount * RING_BONUS_PER_RING;
        score += lastTimeBonus + lastRingBonus;
    }

    @Override
    public void spawnItem(Item item) {
        items.add(item);
    }

    @Override
    public void playSound(String id) {
        audio.playSfx(id);
    }

    @Override
    public void playJingle(String name) {
        audio.playJingle(name);
    }

    private int timeBonus() {
        int index = (timeFrames / 60) / 15;
        if (index >= TIME_BONUS_TABLE.length) return 0;
        return TIME_BONUS_TABLE[index];
    }
}
