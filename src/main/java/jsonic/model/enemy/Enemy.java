package jsonic.model.enemy;

import java.awt.Rectangle;

import jsonic.model.physics.IPhysicsWorld;
import jsonic.utils.GameConstants;

/**
 * Base class of the enemies (badniks). Separate from Item because touching an enemy
 * either defeats it or hurts the player, see Level.checkEnemyCollisions().
 * The sprites are in view.enemyview.
 */
public abstract class Enemy {

    public int worldX;
    public int worldY;

    public Rectangle solidArea = new Rectangle(0, 0, GameConstants.TILE_SIZE, GameConstants.TILE_SIZE);

    public boolean defeated = false;
    public boolean facingRight = true;

    /** Called every frame. */
    public abstract void update(IPhysicsWorld world);
}
