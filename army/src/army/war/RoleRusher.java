package army.war;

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
 * Team Rusher role: max-speed aggressive flanker that dives enemy positions along a tight spiral,
 * jukes incoming fire, shares spotter telemetry, and never shoots through teammates.
 */
public abstract class RoleRusher extends ArmyBotBase {
    private long nextJukeTime = 0;

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            broadcastAllyPos();
            EnemySnapshot target = selectRusherTarget();
            double moveAngle;

            if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                double approachOffset = (target.distance > 180.0) ? (Math.PI / 3.4) : (Math.PI / 2.0);
                moveAngle = bearing + moveOrientation * approachOffset;

                if (getTime() >= nextJukeTime) {
                    if (Math.random() < 0.4) {
                        moveOrientation = -moveOrientation;
                    }
                    nextJukeTime = getTime() + 12 + (long) (Math.random() * 10);
                }

                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.11, true);
            } else {
                moveAngle = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0);
            }

            moveAngle = applyAllySeparation(moveAngle);
            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 135.0, 24.0, 120.0);
            updateRadar(target);
            execute();
        }
    }

    private EnemySnapshot selectRusherTarget() {
        EnemySnapshot best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (EnemySnapshot e : getAllEnemies()) {
            if (!e.alive || e.teammate) {
                continue;
            }
            double dist = GeoMath.distance(getX(), getY(), e.x, e.y);
            // Rushers prioritize enemy Snipers/Bombers when within striking distance, or nearest hostile
            double roleBias = (e.name.contains("Sniper") || e.name.contains("Bomber")) ? -90.0 : 0.0;
            double score = dist + e.energy * 1.8 + roleBias;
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
            if (snap.detectBulletEnergyDrop() > 0 && Math.random() < 0.65) {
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
        drawTargetLine(g, selectRusherTarget(), Color.CYAN);
    }
}
