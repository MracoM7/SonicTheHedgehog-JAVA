package jsonic.view.renderer;

import java.awt.Color;
import java.awt.Graphics2D;

import jsonic.model.physics.LoopRegion;
import jsonic.view.DebugDraw;
import jsonic.view.Fonts;
import jsonic.view.snapshot.PlayRenderSnapshot;

/** Debug mode: the circle of each loop, its centre and the angles every 45°. */
public class LoopRenderer {

    private static final int TICK_MARKER_RADIUS = 4;
    private static final float DEBUG_TEXT_SIZE = 14f;

    public void draw(Graphics2D g2, PlayRenderSnapshot snap) {
        if (!snap.debugMode || snap.loops == null) return;

        for (LoopRegion loop : snap.loops) {
            int cx = (int) loop.getCenterX() - snap.cameraX;
            int cy = (int) loop.getCenterY() - snap.cameraY;
            int r  = (int) loop.getRadius();

            // only the arc; -90° because drawArc starts at 3 o'clock and our 0° is at 6 o'clock
            g2.setColor(new Color(0x00, 0xE5, 0xFF, 220));
            int startJava = Math.round(loop.getArcStart() - 90f);
            int sweepJava = Math.round(((loop.getArcEnd() - loop.getArcStart()) % 360f + 360f) % 360f);
            DebugDraw.thickArc(g2, cx, cy, r, startJava, sweepJava, DebugDraw.HITBOX_BORDER_THICKNESS);

            g2.setColor(Color.YELLOW);
            g2.drawLine(cx - 5, cy, cx + 5, cy);
            g2.drawLine(cx, cy - 5, cx, cy + 5);

            // angle marks every 45°, only inside the arc
            Color tickColor = new Color(0x00, 0xE5, 0xFF, 140);
            g2.setFont(Fonts.debugSized(DEBUG_TEXT_SIZE));
            for (int deg = 0; deg < 360; deg += 45) {
                if (!loop.isInArc(deg)) continue;
                double a = Math.toRadians(deg);
                int px = cx + (int) (Math.sin(a) * r);
                int py = cy + (int) (Math.cos(a) * r);
                g2.setColor(tickColor);
                g2.fillOval(px - TICK_MARKER_RADIUS, py - TICK_MARKER_RADIUS, TICK_MARKER_RADIUS * 2, TICK_MARKER_RADIUS * 2);
                g2.drawString(deg + "°", px + TICK_MARKER_RADIUS + 2, py);
            }
        }
    }
}
