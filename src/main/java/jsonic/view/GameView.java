package jsonic.view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

import jsonic.utils.GameConstants;
import jsonic.view.renderer.GameOverRenderer;
import jsonic.view.renderer.HUDRenderer;
import jsonic.view.renderer.LevelCompleteRenderer;
import jsonic.view.renderer.LevelRenderer;
import jsonic.view.renderer.PauseRenderer;
import jsonic.view.renderer.StageIntroRenderer;
import jsonic.view.renderer.TitleRenderer;
import jsonic.view.snapshot.*;

/** Singleton panel where the game is drawn. It picks the renderer from the type of snapshot. */
public class GameView extends JPanel implements IView {

    private static GameView instance = null;

    private final LevelRenderer levelRenderer = new LevelRenderer();
    private final HUDRenderer hudRenderer = new HUDRenderer();
    private final TitleRenderer titleRenderer = new TitleRenderer();
    private final PauseRenderer pauseRenderer = new PauseRenderer(levelRenderer, hudRenderer);
    private final GameOverRenderer gameOverRenderer = new GameOverRenderer(levelRenderer, hudRenderer);
    private final LevelCompleteRenderer levelCompleteRenderer = new LevelCompleteRenderer(levelRenderer, hudRenderer);
    private final StageIntroRenderer stageIntroRenderer = new StageIntroRenderer(levelRenderer, hudRenderer);

    // written by the game loop thread, read by the Swing thread
    private volatile IRenderSnapshot currentSnapshot = null;

    private GameView() {
        this.setPreferredSize(new Dimension(GameConstants.SCREEN_WIDTH, GameConstants.SCREEN_HEIGHT));
        this.setBackground(Color.BLACK);
        this.setDoubleBuffered(true);
        this.setFocusable(true);
    }

    // instance methods
    @Override
    public void render(IRenderSnapshot snapshot) {
        this.currentSnapshot = snapshot;
        repaint(); // paintComponent() runs later on the Swing thread
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        IRenderSnapshot snapshot = currentSnapshot;
        if (snapshot == null) return;

        // a copy, so the changes below don't touch Swing's Graphics
        Graphics2D g2 = (Graphics2D) g.create();
        applyRenderingHints(g2);

        // scale the fixed resolution to the panel, keeping the proportions
        // (black bands at the sides in fullscreen)
        double scale = Math.min(
            getWidth() / (double) GameConstants.SCREEN_WIDTH,
            getHeight() / (double) GameConstants.SCREEN_HEIGHT);
        int scaledW = (int) (GameConstants.SCREEN_WIDTH * scale);
        int scaledH = (int) (GameConstants.SCREEN_HEIGHT * scale);
        g2.translate((getWidth() - scaledW) / 2, (getHeight() - scaledH) / 2);
        g2.scale(scale, scale);
        // the background is drawn beyond the screen, so cut it at the edges
        g2.clipRect(0, 0, GameConstants.SCREEN_WIDTH, GameConstants.SCREEN_HEIGHT);

        dispatch(g2, snapshot);

        g2.dispose();
        // reduces tearing on Linux
        java.awt.Toolkit.getDefaultToolkit().sync();
    }

    // one renderer for each type of snapshot
    private void dispatch(Graphics2D g2, IRenderSnapshot snapshot) {
        if (snapshot instanceof PlayRenderSnapshot snap) {
            levelRenderer.draw(g2, snap);
            hudRenderer.draw(g2, snap);
        } else if (snapshot instanceof PauseRenderSnapshot snap) {
            pauseRenderer.draw(g2, snap.gameSnapshot, snap.pauseFrames, snap.selectedOption);
        } else if (snapshot instanceof GameOverRenderSnapshot snap) {
            gameOverRenderer.draw(g2, snap.gameSnapshot);
        } else if (snapshot instanceof LevelCompleteRenderSnapshot snap) {
            levelCompleteRenderer.draw(g2, snap);
        } else if (snapshot instanceof MenuRenderSnapshot snap) {
            titleRenderer.draw(g2, snap);
        } else if (snapshot instanceof StageIntroRenderSnapshot snap) {
            stageIntroRenderer.draw(g2, snap);
        }
    }

    private void applyRenderingHints(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
    }

    // static methods
    public static GameView getInstance() {
        if (instance == null) {
            instance = new GameView();
        }
        return instance;
    }
}
