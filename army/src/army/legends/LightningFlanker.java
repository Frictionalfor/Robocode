package army.legends;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/**
 * Hyper-Agile Minimum-Risk Flanker: evaluates 18 surrounding waypoints every cycle
 * to dodge crowds and close-range threats while firing Virtual-Gun shots.
 */
public class LightningFlanker extends ArmyBotBase {
    private Point2D.Double dest;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(255, 215, 0), new Color(30, 120, 255), Color.CYAN, Color.CYAN);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);
        dest = new Point2D.Double(getX(), getY());

        while (true) {
            EnemySnapshot target = selectClosestHostile();
            pickSafeStep();
            double moveAngle = GeoMath.angleBetween(getX(), getY(), dest.x, dest.y);
            GeoMath.setBackAsFront(this, moveAngle, GeoMath.distance(getX(), getY(), dest.x, dest.y));

            if (target != null) {
                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.065, true);
            }

            updateRadar(target);
            execute();
        }
    }

    private void pickSafeStep() {
        if (dest != null && GeoMath.distance(getX(), getY(), dest.x, dest.y) > 25.0) {
            return;
        }
        double w = getBattleFieldWidth();
        double h = getBattleFieldHeight();
        double bestRisk = Double.POSITIVE_INFINITY;
        Point2D.Double best = new Point2D.Double(w / 2.0, h / 2.0);

        for (int i = 0; i < 18; i++) {
            double ang = (2.0 * Math.PI * i) / 18.0;
            Point2D.Double cand = GeoMath.project(getX(), getY(), ang, 130.0);
            if (cand.x < 34.0 || cand.y < 34.0 || cand.x > w - 34.0 || cand.y > h - 34.0) {
                continue;
            }
            double risk = 0.0;
            for (EnemySnapshot e : getAllEnemies()) {
                if (!e.alive || e.teammate) continue;
                double d = Math.max(40.0, GeoMath.distance(cand.x, cand.y, e.x, e.y));
                risk += 120000.0 / (d * d);
            }
            if (risk < bestRisk) {
                bestRisk = risk;
                best = cand;
            }
        }
        dest = best;
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        dest = null;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), Color.YELLOW);
    }
}
