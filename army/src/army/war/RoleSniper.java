package army.war;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.SquadMessage;
import robocode.HitByBulletEvent;
import robocode.ScannedRobotEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Team Sniper role: holds long-range backline distance, broadcasts enemy positions to allies,
 * uses Virtual-Gun selection with tight alignment tolerance, and respects friendly-fire lanes.
 */
public abstract class RoleSniper extends ArmyBotBase {
    private long nextReversal = 0;

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            broadcastAllyPos();
            EnemySnapshot target = selectSniperTarget();

            double moveAngle = GeoMath.computeAntiGravityAngle(
                    getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                    getAllEnemies(), 3500.0, 28000.0);

            if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                if (target.distance > 440.0) {
                    double orbit = bearing + moveOrientation * (Math.PI / 2.0);
                    moveAngle = Math.atan2(
                            Math.sin(orbit) * 0.45 + Math.sin(moveAngle) * 0.55,
                            Math.cos(orbit) * 0.45 + Math.cos(moveAngle) * 0.55);
                }
                if (getTime() >= nextReversal) {
                    moveOrientation = -moveOrientation;
                    nextReversal = getTime() + 24 + (long) (Math.random() * 16);
                }

                double power = (target.distance < 240.0) ? 3.0
                        : (getEnergy() > 35.0 ? 2.2 : 1.3);
                if (target.energy < 12.0) {
                    power = Math.max(0.2, Math.min(power, (target.energy + 0.1) / 4.0));
                }
                aimAndFire(target, power, 0.05, true);
            }

            moveAngle = applyAllySeparation(moveAngle);
            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 150.0, 24.0, 100.0);
            updateRadar(target);
            execute();
        }
    }

    private EnemySnapshot selectSniperTarget() {
        EnemySnapshot best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (EnemySnapshot e : getAllEnemies()) {
            if (!e.alive || e.teammate) {
                continue;
            }
            double dist = GeoMath.distance(getX(), getY(), e.x, e.y);
            // Prefer low-energy enemies or high-value backliners
            double score = e.energy * 3.8 + dist * 0.6;
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        super.onScannedRobot(e);
        EnemySnapshot snap = getEnemy(e.getName());
        if (snap != null && !snap.teammate) {
            if (snap.detectBulletEnergyDrop() > 0 && snap.distance < 420.0) {
                moveOrientation = -moveOrientation;
            }
            broadcastEnemy(SquadMessage.Type.TARGET_LOCK, snap);
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectSniperTarget(), Color.YELLOW);
    }
}
