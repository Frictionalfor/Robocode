package army.vip;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.SquadMessage;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;
import robocode.ScannedRobotEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * High-speed VIP Assassin: dives past bodyguards along a closing spiral, locking
 * exclusively onto {@link VipConvoy} whenever it is alive and sharing VIP coordinates.
 */
public class AssassinUnit extends ArmyBotBase {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(40, 0, 55), new Color(215, 0, 255), Color.MAGENTA, Color.MAGENTA);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            broadcastAllyPos();
            EnemySnapshot target = selectAssassinTarget();
            double moveAngle;

            if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                double approach = target.distance > 190.0 ? (Math.PI / 3.5) : (Math.PI / 2.0);
                moveAngle = bearing + moveOrientation * approach;

                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.095, true);
            } else {
                moveAngle = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0);
            }

            moveAngle = applyAllySeparation(moveAngle);
            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 135.0, 24.0, 115.0);
            updateRadar(target);
            execute();
        }
    }

    private EnemySnapshot selectAssassinTarget() {
        EnemySnapshot best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (EnemySnapshot e : getAllEnemies()) {
            if (!e.alive || e.teammate) {
                continue;
            }
            double dist = GeoMath.distance(getX(), getY(), e.x, e.y);
            double vipBias = e.name.contains("VipConvoy") ? -650.0 : 0.0;
            double score = dist + e.energy * 2.0 + vipBias;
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
            SquadMessage.Type type = snap.name.contains("VipConvoy")
                    ? SquadMessage.Type.PRIORITY_KILL
                    : SquadMessage.Type.TARGET_LOCK;
            broadcastEnemy(type, snap);
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectAssassinTarget(), Color.MAGENTA);
    }
}
