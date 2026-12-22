package jsonic.utils;

/** The levels of the game. A new level is added only here. */
public final class LevelRegistry {

    private LevelRegistry() {}

    public static final LevelConfig LEVEL_01 = new LevelConfig(
        "GREEN HILL ZONE",
        "/res/levels/green_hill/map.csv",
        "/res/levels/green_hill/visuals.png",
        "/res/levels/green_hill/backgrounds/",
        "/res/levels/green_hill/splash.png",
        "/res/levels/green_hill/music.wav",
        "/res/levels/green_hill/passed.png",
        2,  // startCol
        58  // startRow
    );

    // physics test: slopes, loops and semi-loop, to use with the debug mode
    public static final LevelConfig LEVEL_TEST = new LevelConfig(
        "TEST COURSE",
        "/res/levels/test/map.csv",
        null,
        null,
        null,
        "/res/levels/test/music.wav",
        "/res/levels/test/passed.png",
        2,  // startCol
        58  // startRow
    );

    // levels in the menu; the test one only with the debug mode
    public static final LevelConfig[] ALL = GameConstants.DEBUG_ENABLED
        ? new LevelConfig[] { LEVEL_01, LEVEL_TEST }
        : new LevelConfig[] { LEVEL_01 };
}
