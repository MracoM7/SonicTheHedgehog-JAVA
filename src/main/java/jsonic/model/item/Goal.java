package jsonic.model.item;

import java.awt.Rectangle;

import jsonic.model.audio.ISoundEmitter;
import jsonic.model.entity.ICollector;
import jsonic.utils.GameConstants;

/**
 * End-of-act sign. When touched it spins (a horizontal squish), showing Robotnik
 * for 8 turns and then Sonic for 8 more.
 */
public class Goal extends Item {

    private static final int HALF_CYCLE_FRAMES = 5;
    private static final int CYCLE_FRAMES = HALF_CYCLE_FRAMES * 2;
    private static final int ROBOTNIK_CYCLES = 8;
    private static final int SONIC_CYCLES = 8;
    private static final int TOTAL_CYCLES = ROBOTNIK_CYCLES + SONIC_CYCLES;
    private static final float MIN_SCALE_X = 0.12f;

    public boolean spinning = false;
    public int spinTimer = 0;

    private final ISoundEmitter soundEmitter;

    public Goal(ISoundEmitter soundEmitter) {
        this.soundEmitter = soundEmitter;

        renderHeightTiles = 3;

        // 3x3 tiles, the drawn sprite
        int ts = GameConstants.TILE_SIZE;
        solidArea = new Rectangle(-ts, -ts * 2, ts * 3, ts * 3);
    }

    @Override
    public void update() {
        if (!spinning) return;

        spinTimer++;
        int totalFrames = TOTAL_CYCLES * CYCLE_FRAMES;
        if (spinTimer >= totalFrames) {
            spinning = false;
            scaleX = 1f;
            soundEmitter.playJingle("level_clear");
            return;
        }

        int posInCycle = spinTimer % CYCLE_FRAMES;

        // thin -> full -> thin, so the face changes when the sign is thinnest
        scaleX = (posInCycle < HALF_CYCLE_FRAMES)
            ? MIN_SCALE_X + (1f - MIN_SCALE_X) * posInCycle / HALF_CYCLE_FRAMES
            : 1f - (1f - MIN_SCALE_X) * (posInCycle - HALF_CYCLE_FRAMES) / HALF_CYCLE_FRAMES;
    }

    /** True when the spin is over. */
    public boolean isAnimationDone() {
        return isCollected && !spinning;
    }

    /** Which face to draw. */
    public boolean isShowingRobotnik() {
        if (!isCollected) return true;
        if (!spinning) return false;
        int cycleIndex = spinTimer / CYCLE_FRAMES;
        return cycleIndex < ROBOTNIK_CYCLES;
    }

    @Override
    public void onCollision(ICollector collector) {
        if (isCollected) return;
        isCollected = true;
        spinning = true;
        spinTimer = 0;
        soundEmitter.playSound("goal_touch");
        collector.reachGoal();
    }
}
