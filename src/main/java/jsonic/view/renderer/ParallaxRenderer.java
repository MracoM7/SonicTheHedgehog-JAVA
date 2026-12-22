package jsonic.view.renderer;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import jsonic.utils.GameConstants;
import jsonic.view.SpriteLoader;

/** Parallax background: 4 bands (sky, mountains, hills, water), the farther ones move less. */
public class ParallaxRenderer {

    // the water uses 4 frames to shine
    private static final int WATER_FRAME_TICKS = 8;

    private static final class Layer {
        final BufferedImage[] frames;
        final int frameTicks; // 0 = no animation
        final float scrollFactor; // 0 = still, 1 = moves with the camera
        final int screenY;

        Layer(BufferedImage image, float scrollFactor, int screenY) {
            this(new BufferedImage[] { image }, 0, scrollFactor, screenY);
        }

        Layer(BufferedImage[] frames, int frameTicks, float scrollFactor, int screenY) {
            this.frames = frames;
            this.frameTicks = frameTicks;
            this.scrollFactor = scrollFactor;
            this.screenY = screenY;
        }

        BufferedImage currentFrame(int animTimer) {
            if (frames.length <= 1 || frameTicks <= 0) return frames[0];
            int idx = (animTimer / frameTicks) % frames.length;
            return frames[idx];
        }
    }

    private Layer[] layers = new Layer[0];
    private String loadedFolder;

    // loads the 4 bands of a level, if not loaded yet
    private void loadForLevel(String folder) {
        if (java.util.Objects.equals(folder, loadedFolder)) return;
        loadedFolder = folder;

        if (folder == null) {
            layers = new Layer[0];
            return;
        }

        layers = new Layer[] {
            new Layer(load(folder, "sky.png"), 0.05f, 0),
            new Layer(load(folder, "mountains.png"), 0.15f, 96),
            new Layer(load(folder, "hills.png"), 0.40f, 240),
            // not in file name order: in this order the water moves smoothly
            new Layer(
                new BufferedImage[] {
                    load(folder, "water.png"), load(folder, "water2.png"),
                    load(folder, "water3.png"), load(folder, "water1.png")
                },
                WATER_FRAME_TICKS, 0.60f, 360),
        };
    }

    private BufferedImage load(String folder, String fileName) {
        return SpriteLoader.load(getClass(), folder + fileName);
    }

    // a few extra pixels avoid a thin line between bands in fullscreen
    private static final int OVERLAP_PX = 3;

    public void draw(Graphics2D g2, String backgroundsFolder, int cameraX, int animTimer) {
        loadForLevel(backgroundsFolder);

        for (Layer layer : layers) {
            BufferedImage image = layer.currentFrame(animTimer);
            if (image == null) continue;

            int scaledW = image.getWidth() * GameConstants.SCALE;
            int scaledH = image.getHeight() * GameConstants.SCALE + OVERLAP_PX;

            // cameraX >= 0, so this is between -scaledW and 0
            int scrollX = (int) (cameraX * layer.scrollFactor);
            int startX = -(scrollX % scaledW);

            for (int x = startX; x < GameConstants.SCREEN_WIDTH; x += scaledW) {
                g2.drawImage(image, x, layer.screenY, scaledW, scaledH, null);
            }
        }
    }
}
