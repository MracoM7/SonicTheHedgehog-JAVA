package jsonic.view.renderer;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import jsonic.utils.GameConstants;
import jsonic.view.Fonts;
import jsonic.view.SpriteLoader;
import jsonic.view.snapshot.PlayRenderSnapshot;

/**
 * Draws score, time, rings and lives with sprites cut from the original HUD.
 * RINGS blinks with 0 rings, TIME in the last minute.
 */
public class HUDRenderer {

    private static final int GLYPH_WIDTH = 7;
    private static final int GLYPH_HEIGHT = 11;
    private static final int COLON_INDEX = 10; // in hud_digits.png, after 0-9
    private static final int SCALE = GameConstants.SCALE;
    private static final double LIFE_DIGIT_SCALE = SCALE * 0.65; // smaller, next to the small "x"

    // layout in original pixels
    private static final int MARGIN_X_NATIVE = 10;
    private static final int ROW_Y_SCORE_NATIVE = 10;
    private static final int ROW_Y_TIME_NATIVE = 30;
    private static final int ROW_Y_RINGS_NATIVE = 50;
    private static final int DIGIT_COLUMN_X_NATIVE = 65;
    private static final int LIVES_MARGIN_NATIVE = 10;
    private static final int LIVES_ICON_GAP_NATIVE = 4;
    private static final int LIVES_ROW_GAP_NATIVE = 2;

    private static final int ROW_Y_DEBUG_FPS_NATIVE = 95;
    private static final int ROW_Y_DEBUG_X_NATIVE = 110;
    private static final int ROW_Y_DEBUG_Y_NATIVE = 125;

    private static final int TIME_WARNING_FRAMES = GameConstants.TIME_LIMIT_FRAMES - 60 * GameConstants.FPS; // last minute
    private static final int BLINK_INTERVAL_FRAMES = 16;

    private final BufferedImage[] digitGlyphs = new BufferedImage[11];
    private BufferedImage labelScore;
    private BufferedImage labelTime;
    private BufferedImage labelTimeRed;
    private BufferedImage labelRings;
    private BufferedImage labelRingsRed;
    private BufferedImage lifeIcon;
    private BufferedImage labelSonic;
    private BufferedImage xChar;

    public HUDRenderer() {
        loadFont();
    }

    private void loadFont() {
        BufferedImage sheet = SpriteLoader.load(getClass(), "/res/sprites/hud/hud_digits.png");
        if (sheet != null) {
            for (int i = 0; i < digitGlyphs.length; i++) {
                digitGlyphs[i] = sheet.getSubimage(i * GLYPH_WIDTH, 0, GLYPH_WIDTH, GLYPH_HEIGHT);
            }
        }
        labelScore = SpriteLoader.load(getClass(), "/res/sprites/hud/hud_label_score.png");
        labelTime = SpriteLoader.load(getClass(), "/res/sprites/hud/hud_label_time.png");
        labelTimeRed = SpriteLoader.load(getClass(), "/res/sprites/hud/hud_label_time_red.png");
        labelRings = SpriteLoader.load(getClass(), "/res/sprites/hud/hud_label_rings.png");
        labelRingsRed = SpriteLoader.load(getClass(), "/res/sprites/hud/hud_label_rings_red.png");
        lifeIcon = SpriteLoader.load(getClass(), "/res/sprites/hud/hud_life_icon.png");
        labelSonic = SpriteLoader.load(getClass(), "/res/sprites/hud/hud_label_sonic.png");
        xChar = SpriteLoader.load(getClass(), "/res/sprites/hud/hud_x_char.png");
    }

    public void draw(Graphics2D g2, PlayRenderSnapshot snap) {

        int digitYOffset = (labelRings.getHeight() * SCALE - GLYPH_HEIGHT * SCALE) / 2; // digits centred on the label

        boolean blinkOn = (snap.timeFrames / BLINK_INTERVAL_FRAMES) % 2 == 0;
        boolean ringsWarning = snap.ringCount == 0;
        boolean timeWarning = snap.timeFrames >= TIME_WARNING_FRAMES;

        int marginX = MARGIN_X_NATIVE * SCALE;
        int rowScoreY = ROW_Y_SCORE_NATIVE * SCALE;
        int rowTimeY = ROW_Y_TIME_NATIVE * SCALE;
        int rowRingsY = ROW_Y_RINGS_NATIVE * SCALE;
        int digitX = DIGIT_COLUMN_X_NATIVE * SCALE;

        drawLabel(g2, labelScore, marginX, rowScoreY);
        drawBitmapNumber(g2, String.valueOf(snap.score), digitX, rowScoreY + digitYOffset, SCALE);

        drawLabel(g2, (timeWarning && blinkOn) ? labelTimeRed : labelTime, marginX, rowTimeY);
        drawBitmapNumber(g2, formatTime(snap.timeFrames), digitX, rowTimeY + digitYOffset, SCALE);

        drawLabel(g2, (ringsWarning && blinkOn) ? labelRingsRed : labelRings, marginX, rowRingsY);
        drawBitmapNumber(g2, String.valueOf(snap.ringCount), digitX, rowRingsY + digitYOffset, SCALE);

        drawLivesIndicator(g2, snap.lives);

        // debug info
        if (snap.debugMode) {
            g2.setFont(Fonts.sized(10f * SCALE + 2f));
            Fonts.drawOutlinedText(g2, "FPS: " + snap.fps, marginX, ROW_Y_DEBUG_FPS_NATIVE * SCALE, Color.YELLOW, Fonts.Align.LEFT);
            Fonts.drawOutlinedText(g2, "X: " + (int) snap.player.getX(), marginX, ROW_Y_DEBUG_X_NATIVE * SCALE, Color.YELLOW, Fonts.Align.LEFT);
            Fonts.drawOutlinedText(g2, "Y: " + (int) snap.player.getY(), marginX, ROW_Y_DEBUG_Y_NATIVE * SCALE, Color.YELLOW, Fonts.Align.LEFT);
        }
    }

    /** Lives, bottom left. */
    private void drawLivesIndicator(Graphics2D g2, int lives) {
        int iconX = LIVES_MARGIN_NATIVE * SCALE;
        int iconY = GameConstants.SCREEN_HEIGHT - lifeIcon.getHeight() * SCALE - LIVES_MARGIN_NATIVE * SCALE;
        drawLabel(g2, lifeIcon, iconX, iconY);

        int textX = iconX + lifeIcon.getWidth() * SCALE + LIVES_ICON_GAP_NATIVE * SCALE;
        drawLabel(g2, labelSonic, textX, iconY);

        int xCharH = xChar.getHeight() * SCALE;
        int xCharY = iconY + labelSonic.getHeight() * SCALE + LIVES_ROW_GAP_NATIVE * SCALE;
        drawLabel(g2, xChar, textX, xCharY);

        int digitH = (int) Math.round(GLYPH_HEIGHT * LIFE_DIGIT_SCALE);
        int digitX = textX + xChar.getWidth() * SCALE + LIVES_ROW_GAP_NATIVE * SCALE;
        int digitY = xCharY + (xCharH - digitH) / 2;
        drawBitmapNumber(g2, String.valueOf(lives), digitX, digitY, LIFE_DIGIT_SCALE);
    }

    private void drawLabel(Graphics2D g2, BufferedImage label, int x, int y) {
        g2.drawImage(label, x, y, label.getWidth() * SCALE, label.getHeight() * SCALE, null);
    }

    /** Draws digits and ':' with the hud_digits.png sprites. */
    private void drawBitmapNumber(Graphics2D g2, String text, int x, int y, double scale) {
        int cellW = (int) Math.round(GLYPH_WIDTH * scale);
        int digitH = (int) Math.round(GLYPH_HEIGHT * scale);
        int cursorX = x;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            int glyph;
            if (c == ':') {
                glyph = COLON_INDEX;
            } else if (c >= '0' && c <= '9') {
                glyph = c - '0';
            } else {
                continue;
            }
            g2.drawImage(digitGlyphs[glyph], cursorX, y, cellW, digitH, null);
            cursorX += cellW;
        }
    }

    /** M:SS */
    private String formatTime(int timeFrames) {
        int totalSeconds = timeFrames / GameConstants.FPS;
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format("%d:%02d", minutes, seconds);
    }
}
