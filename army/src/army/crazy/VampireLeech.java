package army.crazy;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Patient melee vulture. Repels strongly from early multi-bot brawls to preserve energy,
 * snipes weakened targets (< 28 energy) for easy kill bonuses, then hunts aggressively in 1v1.
 */
public class VampireLeech extends ArmyBotBase {
    @Override
    protected void configureColors() {
        setBodyColor(new Color(40, 20, 55));
        setGunColor(new Color(160, 0, 90));
        setRadarColor(Color.MAGENTA);
        setBulletColor(new Color(200, 0, 120));
        setScanColor(Color.MAGENTA);
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectVultureTarget();
            double moveAngle;

            if (getOthers() > 2) {
                // Maximum repulsion from nearby fighters in crowded melee
                moveAngle = GeoMath.computeAntiGravityAngle(
                        getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                        getAllEnemies(), 3000.0, 35000.0);
            } else if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                moveAngle = bearing + moveOrientation * (Math.PI / 2.0 - 0.15);
            } else {
                moveAngle = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0);
            }

            if (target != null) {
                boolean safeToShoot = (getOthers() <= 2)
                        || (target.energy < 28.0)
                        || (target.distance < 220.0);
                if (safeToShoot) {
                    double power = TargetingEngine.chooseBulletPower(
                            target.distance, getEnergy(), target.energy);
                    aimAndFire(target, power, 0.06, true);
                }
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 150.0, 26.0, 110.0);
            updateRadar(target);
            execute();
        }
    }

    private EnemySnapshot selectVultureTarget() {
        EnemySnapshot best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (EnemySnapshot e : getAllEnemies()) {
            if (!e.alive || e.teammate) {
                continue;
            }
            double dist = GeoMath.distance(getX(), getY(), e.x, e.y);
            // Strongly prefer nearly dead victims
            double score = e.energy * 6.5 + dist * 0.5;
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectVultureTarget(), Color.MAGENTA);
    }
}
