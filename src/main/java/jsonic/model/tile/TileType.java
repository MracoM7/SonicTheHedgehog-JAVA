package jsonic.model.tile;

public final class TileType {

    private TileType() {}

    // heightmap tables

    private final static int TS = jsonic.utils.GameConstants.TILE_SIZE;

    public static final int[] HM_SLOPE_R_22 = new int[TS];
    public static final int[] HM_SLOPE_L_22 = new int[TS];

    static {
        for (int i = 0; i < TS; i++) {

            // 22.5° slope - TileMap already compresses X across a 2-tile pair, do NOT halve i
            // again here or the surface never reaches the top/bottom of the tile within a pair
            HM_SLOPE_R_22[i] = (TS - 1) - i;
            HM_SLOPE_L_22[i] = i;
        }
    }

    // physics queries (static lookups by tile id)

    /**
     * Surface angle in degrees (0°-360°, counter-clockwise).
     *   0°   = flat floor
     *  90°   = right wall
     * 180°   = ceiling
     * 270°   = left wall
     */
    public static float getAngle(int tileID) {
        switch (tileID) {
            case TileID.FULL: case TileID.THREE_FOUR: case TileID.HALF: case TileID.ONE_FOUR: return 0.0f;
            case TileID.SLOPE_R_22: return 22.5f;
            case TileID.SLOPE_L_22: return 337.5f;
            default: return 0.0f;
        }
    }

    /** Tile heightmap (top-to-surface distance per X column); null for rectangular tiles, markers and air. */
    public static int[] getHeightmap(int tileID) {
        switch (tileID) {
            case TileID.SLOPE_R_22: return HM_SLOPE_R_22;
            case TileID.SLOPE_L_22: return HM_SLOPE_L_22;
            default: return null;
        }
    }

    /** True if the tile has a non-rectangular surface (slope). */
    public static boolean isSlope(int tileID) {
        return tileID == TileID.SLOPE_R_22 || tileID == TileID.SLOPE_L_22;
    }

    /** Local Y (from the tile top) where THREE_FOUR/HALF/ONE_FOUR become solid; 0 for any other tile. */
    public static int getSolidTopOffset(int tileID) {
        switch (tileID) {
            case TileID.THREE_FOUR: return TS / 4;
            case TileID.HALF: return TS / 2;
            case TileID.ONE_FOUR: return TS * 3 / 4;
            default: return 0;
        }
    }
}
