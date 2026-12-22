package jsonic.model.tile;

/** Shape of each tile type: angle, heightmap and solid top. */
public final class TileType {

    private TileType() {}

    private final static int TS = jsonic.utils.GameConstants.TILE_SIZE;

    public static final int[] HM_SLOPE_R_22 = new int[TS];
    public static final int[] HM_SLOPE_L_22 = new int[TS];

    static {
        // TileMap already spreads these over two tiles (resolveLocalX), so i is not halved here
        for (int i = 0; i < TS; i++) {
            HM_SLOPE_R_22[i] = (TS - 1) - i;
            HM_SLOPE_L_22[i] = i;
        }
    }

    /** Surface angle in degrees, counter-clockwise; 0 for flat tiles. */
    public static float getAngle(int tileID) {
        switch (tileID) {
            case TileID.SLOPE_R_22: return 22.5f;
            case TileID.SLOPE_L_22: return 337.5f;
            default: return 0.0f;
        }
    }

    /** Distance from the tile top to the surface for each column; null for tiles that are not slopes. */
    public static int[] getHeightmap(int tileID) {
        switch (tileID) {
            case TileID.SLOPE_R_22: return HM_SLOPE_R_22;
            case TileID.SLOPE_L_22: return HM_SLOPE_L_22;
            default: return null;
        }
    }

    /** True for the 22.5° slopes. */
    public static boolean isSlope(int tileID) {
        return tileID == TileID.SLOPE_R_22 || tileID == TileID.SLOPE_L_22;
    }

    /** Where THREE_FOUR, HALF and ONE_FOUR start, from the tile top; 0 for the others. */
    public static int getSolidTopOffset(int tileID) {
        switch (tileID) {
            case TileID.THREE_FOUR: return TS / 4;
            case TileID.HALF: return TS / 2;
            case TileID.ONE_FOUR: return TS * 3 / 4;
            default: return 0;
        }
    }
}
