package army.war;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.SquadMessage;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;
import robocode.ScannedRobotEvent;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Team Bomber role: mid-range heavy ordnance tank alternating 3.0-power siege blasts
 * with sweeping 3-ray barrage bursts, strictly holding fire whenever an ally crosses the lane.
 */
public abstract class RoleBomber extends ArmyBotBase {
    private int burstStep = 0;

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            broadcastAllyPos();
            EnemySnapshot target = selectTacticalHostile();
            double moveAngle = GeoMath.computeAntiGravityAngle(
                    getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                    getAllEnemies(), 3800.0, 19000.0);

            if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                double radialBias = GeoMath.clamp((target.distance - 320.0) / 260.0, -0.45, 0.45);
                double strafe = bearing + moveOrientation * (Math.PI / 2.0 - radialBias);
                moveAngle = Math.atan2(
                        Math.sin(strafe) * 0.55 + Math.sin(moveAngle) * 0.45,
                        Math.cos(strafe) * 0.55 + Math.cos(moveAngle) * 0.45);

                fireOrdnance(target);
            }

            moveAngle = applyAllySeparation(moveAngle);
            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 145.0, 24.0, 100.0);
            updateRadar(target);
            execute();
        }
    }

    private void fireOrdnance(EnemySnapshot target) {
        boolean siegeShot = (burstStep % 4 == 0) || target.distance < 220.0;
        double power = siegeShot ? 3.0 : 1.7;
        if (getEnergy() < 22.0) {
            power = Math.min(power, 1.1);
        }
        power = GeoMath.clamp(power, 0.1, Math.min(3.0, Math.max(0.1, getEnergy() - 0.2)));

        double baseAim = TargetingEngine.circularAim(
                getX(), getY(), target, power, getBattleFieldWidth(), getBattleFieldHeight());

        double spread = 0.0;
        if (!siegeShot) {
            double[] pattern = new double[]{-0.09, 0.0, 0.09};
            spread = pattern[burstStep % pattern.length];
        }
        double aimAngle = Utils.normalAbsoluteAngle(baseAim + spread);
        setTurnGunRightRadians(Utils.normalRelativeAngle(aimAngle - getGunHeadingRadians()));

        double targetDist = GeoMath.distance(getX(), getY(), target.x, target.y);
        if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) <= 0.08
                && getEnergy() > power + 0.1
                && !isFriendlyInLineOfFire(aimAngle, targetDist, power)) {
            setFire(power);
            burstStep++;
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        super.onScannedRobot(e);
        EnemySnapshot snap = getEnemy(e.getName());
        if (snap != null && !snap.teammate) {
            broadcastEnemy(SquadMessage.Type.TARGET_LOCK, snap);
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectTacticalHostile(), Color.MAGENTA);
    }
}
