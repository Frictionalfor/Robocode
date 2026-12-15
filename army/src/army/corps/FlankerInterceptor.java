package army.corps;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Aggressive hunter-killer flanker that targets weakened enemies for kill-bonus energy
 * and spirals inward along a 45-degree tangent.
 */
public class FlankerInterceptor extends ArmyBotBase {
    private long lastFlip = 0;

    @Override
    protected void configureColors() {
        setBodyColor(new Color(255, 130, 0));
        setGunColor(new Color(45, 45, 45));
        setRadarColor(Color.ORANGE);
        setBulletColor(Color.ORANGE);
        setScanColor(Color.YELLOW);
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectWeakestTarget();
            double moveAngle;

            if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                // 45-degree closing spiral when far, perpendicular orbit when close
                double approachOffset = (target.distance > 220.0) ? (Math.PI / 3.2) : (Math.PI / 2.0);
                moveAngle = bearing + moveOrientation * approachOffset;

                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.09, true);
            } else {
                moveAngle = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 140.0, 24.0, 110.0);
            updateRadar(target);
            execute();
        }
    }

    private EnemySnapshot selectWeakestTarget() {
        EnemySnapshot best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (EnemySnapshot e : getAllEnemies()) {
            if (!e.alive || e.teammate) {
                continue;
            }
            double dist = GeoMath.distance(getX(), getY(), e.x, e.y);
            double score = dist * 0.75 + e.energy * 5.0;
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        if (getTime() - lastFlip > 10) {
            moveOrientation = -moveOrientation;
            lastFlip = getTime();
        }
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectWeakestTarget(), Color.ORANGE);
    }
}
