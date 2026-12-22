package jsonic.view.renderer;

import java.awt.Graphics2D;

import jsonic.view.snapshot.PlayRenderSnapshot;

/**
 * Draws the level in this order: parallax background, items behind the level image,
 * level image, loops (debug), the other items, enemies, player.
 */
public class LevelRenderer {

    private final TileRenderer tileRenderer = new TileRenderer();
    private final ItemRenderer itemRenderer = new ItemRenderer();
    private final EnemyRenderer enemyRenderer = new EnemyRenderer();
    private final PlayerRenderer playerRenderer = new PlayerRenderer();
    private final LoopRenderer loopRenderer = new LoopRenderer();

    public void draw(Graphics2D g2, PlayRenderSnapshot snap) {
        draw(g2, snap, true);
    }

    /** @param animate false stops the player animation (pause, game over). */
    public void draw(Graphics2D g2, PlayRenderSnapshot snap, boolean animate) {
        tileRenderer.drawParallax(g2, snap);
        itemRenderer.draw(g2, snap, true);
        tileRenderer.drawVisuals(g2, snap);
        loopRenderer.draw(g2, snap);
        itemRenderer.draw(g2, snap, false);
        enemyRenderer.draw(g2, snap);
        playerRenderer.draw(g2, snap, animate);
    }
}
