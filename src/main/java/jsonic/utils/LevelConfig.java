package jsonic.utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/** Everything one level needs: its map, art, music and spawn point. See LevelRegistry for the actual instances. */
public final class LevelConfig {

    // shown in the menu's level picker (TitleRenderer) - the only thing that identifies
    // a level to the player, so the menu never has to know level names itself
    public final String displayName;

    public final String mapCsvPath;
    // the level's background art: only its path lives here, the image itself is loaded and
    // drawn by the View (TileRenderer), so nothing the Model touches holds graphics objects
    public final String backgroundImagePath;
    // world size in pixels: the background art's own size scaled up, read from the image file
    // header without decoding it, or the fixed map size for a level with no art (LEVEL_TEST)
    public final int worldWidth;
    public final int worldHeight;

    // classpath folder ParallaxRenderer loads sky/mountains/hills/water from for this
    // level, and the splash card StageIntroRenderer shows on entry - null means "none"
    // (e.g. LEVEL_TEST, a physics test course with no scenery of its own)
    public final String backgroundsFolder;
    public final String splashCardPath;

    // this level's own background music, played on entry (see Level.loadLevel()) - null
    // means silence, same "none" convention as backgroundsFolder/splashCardPath above
    public final String musicPath;

    // this level's own results-screen card (LevelCompleteRenderer) - unlike the fields
    // above, null here doesn't mean "no card": every level is meant to have one, so a
    // missing/unset one falls back to a shared passed_generic.png instead of skipping it
    public final String passedCardPath;

    public final int startCol;
    public final int startRow;

    public LevelConfig(String displayName, String mapCsvPath, String backgroundImagePath, String backgroundsFolder,
                        String splashCardPath, String musicPath, String passedCardPath, int startCol, int startRow) {
        this.displayName = displayName;
        this.mapCsvPath = mapCsvPath;
        this.backgroundImagePath = backgroundImagePath;
        int[] artSize = readImageSize(backgroundImagePath);
        this.worldWidth = (artSize != null) ? artSize[0] * GameConstants.SCALE : GameConstants.WORLD_WIDTH;
        this.worldHeight = (artSize != null) ? artSize[1] * GameConstants.SCALE : GameConstants.WORLD_HEIGHT;
        this.backgroundsFolder = backgroundsFolder;
        this.splashCardPath = splashCardPath;
        this.musicPath = musicPath;
        this.passedCardPath = passedCardPath;
        this.startCol = startCol;
        this.startRow = startRow;
    }

    /** {width, height} of the image at path, in its own pixels, or null if there is none or it can't be read. */
    private static int[] readImageSize(String path) {
        if (path == null || path.isEmpty()) return null;
        try (InputStream is = LevelConfig.class.getResourceAsStream(path)) {
            if (is == null) {
                System.err.println("LevelConfig: image not found: " + path);
                return null;
            }
            try (ImageInputStream iis = ImageIO.createImageInputStream(is)) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
                if (!readers.hasNext()) return null;
                ImageReader reader = readers.next();
                try {
                    reader.setInput(iis);
                    return new int[] { reader.getWidth(0), reader.getHeight(0) };
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException e) {
            System.err.println("LevelConfig: failed to read image size: " + path + " (" + e + ")");
            return null;
        }
    }
}
