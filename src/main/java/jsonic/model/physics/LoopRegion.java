package jsonic.model.physics;

import jsonic.model.physics.IPhysicsWorld.SensorDirection;
import jsonic.model.physics.IPhysicsWorld.SensorResult;
import jsonic.model.tile.TileID;

/**
 * An arc of a circle, used for loops and curves: a heightmap has one height per column
 * and can't describe a vertical or upside-down surface. The player runs on the inside.
 * Angles: bottom = 0°, right = 90°, top = 180°, left = 270°.
 */
public final class LoopRegion {

    private final float cx;
    private final float cy;
    private final float radius;

    private final float arcStartDeg; // 0-360
    private final float arcEndDeg; // 0-360

    public LoopRegion(float centerX, float centerY, float radius,
                      float arcStartDeg, float arcEndDeg) {
        this.cx = centerX;
        this.cy = centerY;
        this.radius = radius;
        this.arcStartDeg = arcStartDeg;
        this.arcEndDeg = arcEndDeg;
    }

    public float getCenterX() { return cx; }
    public float getCenterY() { return cy; }
    public float getRadius() { return radius; }
    public float getArcStart() { return arcStartDeg; }
    public float getArcEnd() { return arcEndDeg; }

    // inside the whole circle, whatever the arc
    public boolean containsPoint(float px, float py) {
        float dx = px - cx, dy = py - cy;
        return dx * dx + dy * dy < radius * radius;
    }

    // intersection of the sensor with the circle, only inside the arc
    public SensorResult castSensor(int tipX, int tipY, SensorDirection dir,
                                   int lookBack, int lookFwd) {
        boolean vertical = (dir == SensorDirection.DOWN || dir == SensorDirection.UP);
        int sign = (dir == SensorDirection.DOWN || dir == SensorDirection.RIGHT) ? +1 : -1;

        float fixed = vertical ? tipX : tipY;
        float centerAlongCast = vertical ? cy : cx;
        float centerOnFixed = vertical ? cx : cy;

        float disc = radius * radius - (fixed - centerOnFixed) * (fixed - centerOnFixed);
        if (disc < 0) return SensorResult.NONE; // the sensor misses the circle
        float root = (float) Math.sqrt(disc);

        float s1 = centerAlongCast - root;
        float s2 = centerAlongCast + root;

        int tip = vertical ? tipY : tipX;
        int winLo = Math.min(tip + sign * (-lookBack), tip + sign * lookFwd);
        int winHi = Math.max(tip + sign * (-lookBack), tip + sign * lookFwd);

        int best = TileID.NO_SURFACE;
        int bestProj = Integer.MAX_VALUE;
        float bestAngle = 0f;

        for (float s : new float[]{ s1, s2 }) {
            int si = Math.round(s);
            if (si < winLo || si > winHi) continue;

            float hx = vertical ? fixed : si;
            float hy = vertical ? si : fixed;
            float hitAngle = (float) Math.toDegrees(Math.atan2(hx - cx, hy - cy));
            if (hitAngle < 0) hitAngle += 360f;

            if (!isInArc(hitAngle)) continue;

            int proj = sign * si;
            if (proj < bestProj) {
                bestProj = proj;
                best = si;
                bestAngle = hitAngle;
            }
        }

        if (best == TileID.NO_SURFACE) return SensorResult.NONE;
        return new SensorResult(true, best, bestAngle);
    }

    // true if the angle is inside the arc, also across 0°
    public boolean isInArc(float angle) {
        float a = ((angle % 360f) + 360f) % 360f;
        float s = ((arcStartDeg % 360f) + 360f) % 360f;
        float e = ((arcEndDeg % 360f) + 360f) % 360f;
        if (s <= e) return a >= s && a <= e;
        else return a >= s || a <= e;
    }
}
