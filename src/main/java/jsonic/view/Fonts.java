package jsonic.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.io.IOException;
import java.io.InputStream;

import jsonic.utils.GameConstants;

/** Loads font.otf once and draws text with a black outline. */
public final class Fonts {

    private static final String FONT_PATH = "/res/fonts/font.otf";
    private static final Font BASE = load();

    // small debug text: a plain font is easier to read
    private static final Font DEBUG_BASE = new Font(Font.MONOSPACED, Font.BOLD, 1);

    private static final Color OUTLINE_COLOR = Color.BLACK;
    private static final int OUTLINE_OFFSET = 1 * GameConstants.SCALE;

    // fixed space between letters, the font's own spacing is uneven
    private static final int LETTER_SPACING = 1 * GameConstants.SCALE;

    private Fonts() {}

    private static Font load() {
        try (InputStream in = Fonts.class.getResourceAsStream(FONT_PATH)) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (IOException | FontFormatException e) {
            e.printStackTrace();
            System.err.println("Fonts: failed to load font.otf, falling back to a system font");
            return new Font(Font.SANS_SERIF, Font.PLAIN, 1);
        }
    }

    public static Font sized(float size) {
        return BASE.deriveFont(size);
    }

    /** Monospaced font for the debug mode. */
    public static Font debugSized(float size) {
        return DEBUG_BASE.deriveFont(size);
    }

    public enum Align { LEFT, CENTER, RIGHT }

    /** Centred on x. */
    public static void drawOutlinedText(Graphics2D g2, String text, int x, int y, Color fill) {
        drawOutlinedText(g2, text, x, y, fill, Align.CENTER);
    }

    /** Draws the text one letter at a time, with a black outline along the shape of each letter. */
    public static void drawOutlinedText(Graphics2D g2, String text, int x, int y, Color fill, Align align) {
        Object previousHint = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        Stroke previousStroke = g2.getStroke();
        g2.setStroke(new BasicStroke(2f * OUTLINE_OFFSET, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        FontRenderContext frc = g2.getFontRenderContext();
        Font font = g2.getFont();
        FontMetrics fm = g2.getFontMetrics();
        int textW = spacedWidth(fm, text);
        int cursorX = switch (align) {
            case LEFT -> x;
            case CENTER -> x - textW / 2;
            case RIGHT -> x - textW;
        };

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            GlyphVector gv = font.createGlyphVector(frc, String.valueOf(c));
            Shape outline = gv.getOutline(cursorX, y);

            g2.setColor(OUTLINE_COLOR);
            g2.draw(outline);
            g2.setColor(fill);
            g2.fill(outline);

            cursorX += fm.charWidth(c) + LETTER_SPACING;
        }

        g2.setStroke(previousStroke);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
            previousHint != null ? previousHint : RenderingHints.VALUE_ANTIALIAS_DEFAULT);
    }

    private static int spacedWidth(FontMetrics fm, String text) {
        int w = 0;
        for (int i = 0; i < text.length(); i++) w += fm.charWidth(text.charAt(i)) + LETTER_SPACING;
        return text.isEmpty() ? 0 : w - LETTER_SPACING;
    }
}
