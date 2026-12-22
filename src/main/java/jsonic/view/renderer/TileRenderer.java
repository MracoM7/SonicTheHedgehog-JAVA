package jsonic.view.renderer;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

import jsonic.model.tile.TileID;
import jsonic.model.tile.TileMap;
import jsonic.model.tile.TileType;
import jsonic.utils.GameConstants;
import jsonic.utils.LevelConfig;
import jsonic.utils.LevelRegistry;
import jsonic.view.SpriteLoader;
import jsonic.view.snapshot.PlayRenderSnapshot;

/** Draws the level image, the parallax background and, in debug mode, the shape of the tiles. */
public class TileRenderer {

    private final ParallaxRenderer parallaxRenderer = new ParallaxRenderer();

    // level images, loaded in advance so a big image is not decoded while drawing
    private final Map<String, BufferedImage> levelArt = new HashMap<>();

    public TileRenderer() {
        for (LevelConfig config : LevelRegistry.ALL) loadLevelArt(config.backgroundImagePath);
    }

    private BufferedImage loadLevelArt(String path) {
        if (path == null) return null;
        return levelArt.computeIfAbsent(path, p -> SpriteLoader.load(TileRenderer.class, p));
    }

    /** Drawn first, so some items can stay behind the level image. */
    public void drawParallax(Graphics2D g2, PlayRenderSnapshot snap) {
        parallaxRenderer.draw(g2, snap.config.backgroundsFolder, snap.cameraX, snap.timeFrames);
    }

    /** The level image and, in debug mode, the tiles. */
    public void drawVisuals(Graphics2D g2, PlayRenderSnapshot snap) {
        BufferedImage art = loadLevelArt(snap.config.backgroundImagePath);
        if (art != null) {
            drawBackgroundImage(g2, art, snap.cameraX, snap.cameraY);
        }

        if (snap.tileMap.isDebugMode()) {
            drawDebugOverlay(g2, snap.tileMap, snap.cameraX, snap.cameraY);
        }
    }

    private static final int CHUNK_WIDTH = 2048; // below the texture limit of the graphics cards (4096 or 8192)

    private BufferedImage chunkedSource; // the image chunks[] comes from
    private BufferedImage[] chunks;

    /** Draws only the visible part, from the chunks: in fullscreen some graphics cards can't draw the whole image. */
    private void drawBackgroundImage(Graphics2D g2, BufferedImage image, int cameraX, int cameraY) {
        int scale = GameConstants.SCALE;
        BufferedImage[] imgChunks = getChunks(image);

        // visible part, in image pixels
        int srcX1 = Math.max(0, cameraX / scale);
        int srcY1 = Math.max(0, cameraY / scale);
        int srcX2 = Math.min(image.getWidth(), (cameraX + GameConstants.SCREEN_WIDTH) / scale + 1);
        int srcY2 = Math.min(image.getHeight(), (cameraY + GameConstants.SCREEN_HEIGHT) / scale + 1);
        if (srcX1 >= srcX2 || srcY1 >= srcY2) return;

        int firstChunk = srcX1 / CHUNK_WIDTH;
        int lastChunk = (srcX2 - 1) / CHUNK_WIDTH;

        for (int i = firstChunk; i <= lastChunk; i++) {
            BufferedImage chunk = imgChunks[i];
            int chunkOffsetX = i * CHUNK_WIDTH;

            // part of this chunk that is visible
            int cSrcX1 = Math.max(srcX1, chunkOffsetX) - chunkOffsetX;
            int cSrcX2 = Math.min(srcX2, chunkOffsetX + chunk.getWidth()) - chunkOffsetX;

            int dstX1 = (chunkOffsetX + cSrcX1) * scale - cameraX;
            int dstY1 = srcY1 * scale - cameraY;
            int dstX2 = (chunkOffsetX + cSrcX2) * scale - cameraX;
            int dstY2 = srcY2 * scale - cameraY;

            g2.drawImage(chunk, dstX1, dstY1, dstX2, dstY2, cSrcX1, srcY1, cSrcX2, srcY2, null);
        }
    }

    /** Cuts the image into CHUNK_WIDTH wide pieces, once per image. */
    private BufferedImage[] getChunks(BufferedImage source) {
        if (source == chunkedSource) return chunks;

        chunkedSource = source;
        int w = source.getWidth(), h = source.getHeight();
        int count = (w + CHUNK_WIDTH - 1) / CHUNK_WIDTH;
        chunks = new BufferedImage[count];
        for (int i = 0; i < count; i++) {
            int x = i * CHUNK_WIDTH;
            int cw = Math.min(CHUNK_WIDTH, w - x);
            BufferedImage chunk = new BufferedImage(cw, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D cg = chunk.createGraphics();
            cg.drawImage(source, -x, 0, null);
            cg.dispose();
            chunks[i] = chunk;
        }
        return chunks;
    }

    // debug colours, one per tile ID

    private static final Color[] DEBUG_COLORS = {
        new Color(0x1A, 0x1A, 0x1A, 160), // 0 FULL - black
        new Color(0x40, 0x40, 0x40, 160), // 1 THREE_FOUR - anthracite
        new Color(0x80, 0x80, 0x80, 160), // 2 HALF - grey
        new Color(0xB3, 0xB3, 0xB3, 160), // 3 ONE_FOUR - light grey
        new Color(0xAA, 0xAA, 0xAA, 80), // 4 free - grey
        new Color(0x99, 0xCC, 0xFF, 160), // 5 SLOPE_R_22 - pale blue
        new Color(0xAA, 0xAA, 0xAA, 80), // 6 free - grey
        new Color(0xAA, 0xAA, 0xAA, 80), // 7 free - grey
        new Color(0xFF, 0xE0, 0xB3, 160), // 8 SLOPE_L_22 - cream
        new Color(0xAA, 0xAA, 0xAA, 80), // 9 free - grey
        new Color(0x00, 0xFF, 0xCC, 160), // 10 LOOP_CENTER - cyan
        new Color(0x00, 0xCC, 0x99, 160), // 11 LOOP_BOTTOM - teal
        new Color(0xFF, 0xFF, 0x00, 160), // 12 LOOP_ARC_A - yellow
        new Color(0xFF, 0x88, 0x00, 160), // 13 LOOP_ARC_B - bright orange
        new Color(0xAA, 0xAA, 0xAA, 80), // 14 free - grey
        new Color(0xAA, 0xAA, 0xAA, 80), // 15 free - grey
        new Color(0xAA, 0xAA, 0xAA, 80), // 16 free - grey
        new Color(0x00, 0xFF, 0x00, 160), // 17 RING_SPAWN - green
        new Color(0xFF, 0x00, 0x00, 160), // 18 SPIKE_SPAWN - red
        new Color(0xFF, 0xFF, 0xFF, 160), // 19 GOAL_SPAWN - white
        new Color(0x80, 0x00, 0x80, 160), // 20 ENEMY_MOTOBUG_SPAWN - purple
        new Color(0xFF, 0xD7, 0x00, 160), // 21 FLOWER_YELLOW_SPAWN - gold
        new Color(0xFF, 0x69, 0xB4, 160), // 22 FLOWER_PURPLE_A_SPAWN - hot pink
        new Color(0x8B, 0x45, 0x13, 160), // 23 FLOWER_PURPLE_B_SPAWN - saddle brown
        new Color(0xDE, 0xB8, 0x87, 160), // 24 BRIDGE_LEFT_POST - burlywood
        new Color(0xA0, 0x52, 0x2D, 160), // 25 BRIDGE_RIGHT_POST - sienna
        new Color(0x46, 0x82, 0xB4, 160), // 26 ENEMY_BUZZBOMBER_SPAWN - steel blue
        new Color(0x20, 0xB2, 0xAA, 160), // 27 ENEMY_CHOPPER_SPAWN - light sea green
        new Color(0x9C, 0x8A, 0xC8, 160), // 28 ROCK_SPAWN - lavender grey
        new Color(0xD2, 0xB4, 0x14, 160), // 29 SPRING_YELLOW_SPAWN - yellow
    };

    private static Color getDebugColor(int tileID) {
        if (tileID >= 0 && tileID < DEBUG_COLORS.length) return DEBUG_COLORS[tileID];
        return new Color(255, 255, 255, 100);
    }

    // debug overlay

    private void drawDebugOverlay(Graphics2D g2, TileMap tileMap,
            int cameraX, int cameraY) {
        int[][] map = tileMap.getMapTileNum();

        for (int row = 0; row < GameConstants.MAX_WORLD_ROW; row++) {
            for (int col = 0; col < GameConstants.MAX_WORLD_COL; col++) {
                int tileID = map[col][row];
                if (tileID == TileID.AIR)
                    continue;

                int worldX = col * GameConstants.TILE_SIZE;
                int worldY = row * GameConstants.TILE_SIZE;

                // only the visible tiles
                if (!isVisible(worldX, worldY, cameraX, cameraY))
                    continue;

                int screenX = worldX - cameraX;
                int screenY = worldY - cameraY;

                g2.setColor(getDebugColor(tileID));
                drawTileShape(g2, tileID, screenX, screenY);
            }
        }
    }

    /** Draws the shape of a tile with the same heightmap used by the physics. */
    private void drawTileShape(Graphics2D g2, int tileID, int screenX, int screenY) {
        final int TS = GameConstants.TILE_SIZE;

        switch (tileID) {
            case TileID.FULL:
            case TileID.THREE_FOUR:
            case TileID.HALF:
            case TileID.ONE_FOUR:
                int topOffset = TileType.getSolidTopOffset(tileID);
                g2.fillRect(screenX, screenY + topOffset, TS, TS - topOffset);
                break;

            default:
                int[] hm = TileType.getHeightmap(tileID);
                if (hm == null) {
                    g2.fillRect(screenX, screenY, TS, TS);
                    return;
                }
                for (int lx = 0; lx < TS; lx++) {
                    int surfaceOffset = hm[lx];
                    int drawH = TS - surfaceOffset;
                    if (drawH > 0) {
                        g2.fillRect(screenX + lx, screenY + surfaceOffset, 1, drawH);
                    }
                }
                break;
        }
    }

    private boolean isVisible(int worldX, int worldY, int cameraX, int cameraY) {
        return worldX + GameConstants.TILE_SIZE > cameraX - GameConstants.TILE_SIZE
                && worldX - GameConstants.TILE_SIZE < cameraX + GameConstants.SCREEN_WIDTH + GameConstants.TILE_SIZE
                && worldY + GameConstants.TILE_SIZE > cameraY - GameConstants.TILE_SIZE
                && worldY - GameConstants.TILE_SIZE < cameraY + GameConstants.SCREEN_HEIGHT + GameConstants.TILE_SIZE;
    }
}
