package jsonic.model.item;

import java.awt.Rectangle;

import jsonic.model.entity.ICollector;
import jsonic.utils.GameConstants;

/** Spikes: solid like Rock, and they hurt the player who lands on them. */
public class Spike extends Item {

    public Spike() {
        renderHeightTiles = 2f;
        requireLandingFromAbove = true;

        // same area as the drawn sprite
        int ts = GameConstants.TILE_SIZE;
        solidArea = new Rectangle(-ts, -ts, ts * 3, ts * 2);
    }

    @Override
    public void onCollision(ICollector collector) {
        // bounce even while invulnerable, so the player can't stand on the spikes
        collector.bounce();
        collector.takeDamage();
    }
}
