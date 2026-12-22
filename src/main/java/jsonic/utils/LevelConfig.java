package jsonic.utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/** Everything a level needs: map, images, music and start point. The levels are in LevelRegistry. */
public final class LevelConfig {

    public final String displayName; // name in the menu
    public final String mapCsvPath;
    public final String backgroundImagePath; // only the path, the View loads the image

    // size of the level image, or of the map if there is no image
    public final int worldWidth;
    public final int worldHeight;

    // null = none
    public final String backgroundsFolder; // parallax bands
    public final String splashCardPath; // act title card
    public final String musicPath;

    public final String passedCardPath; // null = generic card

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

    /** {width, height} of the image, read from the header without decoding it; null if missing. */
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
