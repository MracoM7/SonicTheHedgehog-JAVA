package jsonic.model.item;

/** Decorative flower that moves up and down. The two markers A and B start half a cycle apart. */
public class FlowerPurple extends Item {

    private static final int[] PINGPONG = {0, 1, 2, 1}; // frames 0-1-2-1
    private static final int BOB_FRAME_HOLD = 14; // ticks per step

    private int spriteCounter = 0;
    public int stepIndex;

    public FlowerPurple(boolean altPhase) {
        fixedFootprintWidthTiles = 2;
        fixedFootprintHeightTiles = 3;
        stepIndex = altPhase ? PINGPONG.length / 2 : 0;
    }

    @Override
    public void update() {
        spriteCounter++;
        if (spriteCounter > BOB_FRAME_HOLD) {
            stepIndex = (stepIndex + 1) % PINGPONG.length;
            spriteCounter = 0;
        }
    }

    /** Frame to draw. */
    public int getCurrentFrameIndex() {
        return PINGPONG[stepIndex];
    }
}
