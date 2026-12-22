package jsonic.model.tile;

/** The numbers used in the map CSV. */
public final class TileID {

    private TileID() {}

    public static final int AIR = -1;

    public static final int FULL = 0;
    public static final int THREE_FOUR = 1;
    public static final int HALF = 2;
    public static final int ONE_FOUR = 3;

    public static final int SLOPE_R_22 = 5;
    public static final int SLOPE_L_22 = 8;

    public static final int LOOP_CENTER = 10;
    public static final int LOOP_BOTTOM = 11; // same column as LOOP_CENTER
    public static final int LOOP_ARC_A = 12;
    public static final int LOOP_ARC_B = 13;

    public static final int RING_SPAWN = 17;
    public static final int SPIKE_SPAWN = 18;
    public static final int GOAL_SPAWN = 19;
    public static final int ENEMY_MOTOBUG_SPAWN = 20;

    // decorations; the purple flower has two markers for two different phases
    public static final int FLOWER_YELLOW_SPAWN = 21;
    public static final int FLOWER_PURPLE_A_SPAWN = 22;
    public static final int FLOWER_PURPLE_B_SPAWN = 23;

    // the two ends of a bridge, one row above its walkable surface
    public static final int BRIDGE_LEFT_POST = 24;
    public static final int BRIDGE_RIGHT_POST = 25;

    public static final int ENEMY_BUZZBOMBER_SPAWN = 26;
    public static final int ENEMY_CHOPPER_SPAWN = 27;

    public static final int ROCK_SPAWN = 28;
    public static final int SPRING_YELLOW_SPAWN = 29;

    public static final int NO_SURFACE = Integer.MAX_VALUE;
}