package jsonic.model.item;

import java.awt.Rectangle;

import jsonic.model.audio.ISoundEmitter;
import jsonic.model.entity.ICollector;
import jsonic.utils.GameConstants;

/** Yellow spring: launches the player upward. */
public class Spring extends Item {

    private static final int EXTENDED_FRAMES = 8;

    // chosen by playtesting (a jump is -19.5)
    private static final float LAUNCH_VELOCITY = -32f;

    public int extendedTimer = 0;

    private final ISoundEmitter soundEmitter;

    public Spring(ISoundEmitter soundEmitter) {
        this.soundEmitter = soundEmitter;

        renderWidthTiles = 2;
        renderBehindVisuals = true; // can be hidden behind the trees of the level image
        requireLandingFromAbove = true;

        // 2x1 tiles, the compressed pose
        int ts = GameConstants.TILE_SIZE;
        solidArea = new Rectangle(-ts / 2, 0, ts * 2, ts);
    }

    @Override
    public void update() {
        if (extendedTimer <= 0) return;
        extendedTimer--;
    }

    @Override
    public void onCollision(ICollector collector) {
        if (extendedTimer > 0) return; // already launching

        collector.launch(LAUNCH_VELOCITY);
        extendedTimer = EXTENDED_FRAMES;
        soundEmitter.playSound("spring");
    }
}
