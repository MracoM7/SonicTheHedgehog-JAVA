package jsonic.model.item;

/** Decorative spinning flower. */
public class FlowerYellow extends Item {

    private static final int FRAME_COUNT = 2;
    private static final int SPIN_FRAME_HOLD = 8; // ticks per frame

    private int spriteCounter = 0;
    public int spriteNum = 0;

    public FlowerYellow() {
        fixedFootprintWidthTiles = 2;
        fixedFootprintHeightTiles = 2;
    }

    @Override
    public void update() {
        spriteCounter++;
        if (spriteCounter > SPIN_FRAME_HOLD) {
            spriteNum = (spriteNum + 1) % FRAME_COUNT;
            spriteCounter = 0;
        }
    }
}
