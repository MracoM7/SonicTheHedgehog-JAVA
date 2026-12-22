package jsonic.view.renderer;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import jsonic.utils.GameConstants;
import jsonic.view.SpriteLoader;
import jsonic.view.snapshot.StageIntroRenderSnapshot;

/** Act title card, first over black and then over the frozen level. */
public class StageIntroRenderer {

    private final LevelRenderer levelRenderer;
    private final HUDRenderer hudRenderer;

    private BufferedImage splash;
    private String loadedPath;

    // the same instances as GameView, so the images are not loaded twice
    public StageIntroRenderer(LevelRenderer levelRenderer, HUDRenderer hudRenderer) {
        this.levelRenderer = levelRenderer;
        this.hudRenderer = hudRenderer;
    }

    // loads the card of the level, if not loaded yet
    private void loadForLevel(String splashCardPath) {
        if (java.util.Objects.equals(splashCardPath, loadedPath)) return;
        loadedPath = splashCardPath;

        splash = splashCardPath == null ? null : SpriteLoader.load(getClass(), splashCardPath);
    }

    public void draw(Graphics2D g2, StageIntroRenderSnapshot snap) {
        loadForLevel(snap.gameSnapshot.config.splashCardPath);

        int screenW = GameConstants.SCREEN_WIDTH;
        int screenH = GameConstants.SCREEN_HEIGHT;

        if (snap.showWorld) {
            levelRenderer.draw(g2, snap.gameSnapshot);
            hudRenderer.draw(g2, snap.gameSnapshot);
        } else {
            g2.setColor(Color.BLACK);
            g2.fillRect(0, 0, screenW, screenH);
        }

        if (splash != null) {
            g2.drawImage(splash, 0, 0, screenW, screenH, null);
        }
    }
}
