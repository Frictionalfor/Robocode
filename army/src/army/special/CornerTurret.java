package army.special;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/**
 * Fortress Corner-Anchor Tank: claims the safest battlefield corner farthest from opponents,
 * oscillates along the corner walls to dodge incoming fire, and fires heavy Virtual-Gun shells.
 */
public class CornerTurret extends ArmyBotBase {
    private static final double MARGIN = 44.0;
    private long nextOscillate = 0;
    private double cornerJitter = 65.0;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(85, 85, 95), new Color(255, 140, 0), Color.ORANGE, Color.ORANGE);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        double w = getBattleFieldWidth();
        double h = getBattleFieldHeight();
        Point2D.Double[] corners = new Point2D.Double[]{
                new Point2D.Double(MARGIN, MARGIN),
                new Point2D.Double(w - MARGIN, MARGIN),
                new Point2D.Double(w - MARGIN, h - MARGIN),
                new Point2D.Double(MARGIN, h - MARGIN)
        };

        while (true) {
            Point2D.Double bestCorner = selectSafestCorner(corners);
            if (getTime() >= nextOscillate) {
                cornerJitter = -cornerJitter;
                nextOscillate = getTime() + 18L;
            }
            double destX = GeoMath.clamp(bestCorner.x + (bestCorner.x < w / 2.0 ? Math.abs(cornerJitter) : -Math.abs(cornerJitter)), MARGIN, w - MARGIN);
            double destY = GeoMath.clamp(bestCorner.y + (bestCorner.y < h / 2.0 ? Math.abs(cornerJitter) * 0.5 : -Math.abs(cornerJitter) * 0.5), MARGIN, h - MARGIN);
            if (cornerJitter < 0) {
                destX = bestCorner.x;
            } else {
                destY = bestCorner.y;
            }

            double moveAngle = GeoMath.angleBetween(getX(), getY(), destX, destY);
            double dist = GeoMath.distance(getX(), getY(), destX, destY);
            GeoMath.setBackAsFront(this, moveAngle, Math.max(20.0, dist));

            EnemySnapshot target = selectTacticalHostile();
            if (target != null) {
                double power = target.distance < 260.0 ? 3.0 : (getEnergy() > 30.0 ? 2.4 : 1.3);
                aimAndFire(target, power, 0.055, true);
            }

            updateRadar(target);
            execute();
        }
    }

    private Point2D.Double selectSafestCorner(Point2D.Double[] corners) {
        Point2D.Double best = corners[0];
        double bestMinDist = -1.0;
        for (Point2D.Double c : corners) {
            double minEnemyDist = Double.POSITIVE_INFINITY;
            for (EnemySnapshot e : getAllEnemies()) {
                if (!e.alive || e.teammate) {
                    continue;
                }
                minEnemyDist = Math.min(minEnemyDist, GeoMath.distance(c.x, c.y, e.x, e.y));
            }
            if (minEnemyDist > bestMinDist) {
                bestMinDist = minEnemyDist;
                best = c;
            }
        }
        return best;
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        cornerJitter = -cornerJitter;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectTacticalHostile(), Color.ORANGE);
    }
}
