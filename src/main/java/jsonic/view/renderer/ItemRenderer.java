package jsonic.view.renderer;

import java.awt.Graphics2D;
import java.util.List;

import jsonic.model.item.Item;
import jsonic.utils.GameConstants;
import jsonic.view.itemview.ItemView;
import jsonic.view.itemview.ItemViewBinder;
import jsonic.view.snapshot.PlayRenderSnapshot;

/** Draws the items through their ItemView. */
public class ItemRenderer {

    /** @param behindVisuals draws only the items with this renderBehindVisuals value. */
    public void draw(Graphics2D g2, PlayRenderSnapshot snap, boolean behindVisuals) {
        List<Item> items = snap.items;
        int cameraX = snap.cameraX;
        int cameraY = snap.cameraY;

        for (Item item : items) {
            if (item.pendingDelete) continue;
            if (item.renderBehindVisuals != behindVisuals) continue;
            if (!isVisible(item, cameraX, cameraY)) continue;

            ItemView view = ItemViewBinder.getInstance().getViewFor(item);
            if (view == null) continue;

            view.draw(g2, item, cameraX, cameraY, snap.debugMode);
        }
    }

    private boolean isVisible(Item item, int cameraX, int cameraY) {
        int margin = GameConstants.TILE_SIZE * 3; // the largest item is 3 tiles
        return item.worldX + margin > cameraX - margin
            && item.worldX - margin < cameraX + GameConstants.SCREEN_WIDTH + margin
            && item.worldY + margin > cameraY - margin
            && item.worldY - margin < cameraY + GameConstants.SCREEN_HEIGHT + margin;
    }
}
