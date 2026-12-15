package army.squad;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.TargetingEngine;
import robocode.Droid;
import robocode.HitByBulletEvent;
import robocode.HitRobotEvent;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Heavy 120-energy blind assault droid with no radar. Fires synchronized volleys purely from
 * teammate radio telemetry, with reactive close-defense fallback if hit while isolated.
 */
public class AssaultDroid extends ArmyBotBase implements Droid {
    private long lastHitAngleTime = -100;
    private double lastHitAbsAngle = 0.0;

    @Override
    protected void configureColors() {
        setBodyColor(new Color(185, 35, 35));
        setGunColor(Color.LIGHT_GRAY);
        setBulletColor(new Color(255, 120, 60));
    }

    @Override
    public void run() {
        initArmyBot();

        while (true) {
            EnemySnapshot target = selectTacticalHostile();
            boolean freshTarget = target != null && (getTime() - target.lastSeenTime) <= 24;
            double moveAngle;

            if (freshTarget) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                double radialBias = GeoMath.clamp((target.distance - 220.0) / 240.0, -0.45, 0.70);
                moveAngle = bearing + moveOrientation * (Math.PI / 2.0 - radialBias);

                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                // Use circular prediction from radio telemetry (do not rely on radar-only virtual gun)
                aimAndFire(target, power, 0.09, false);
            } else if (getTime() - lastHitAngleTime <= 15) {
                // Blind fallback: return fire along incoming hit vector if spotters are dead
                moveAngle = lastHitAbsAngle + moveOrientation * (Math.PI / 2.0);
                setTurnGunRightRadians(Utils.normalRelativeAngle(lastHitAbsAngle - getGunHeadingRadians()));
                if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) < 0.15
                        && getEnergy() > 2.5) {
                    setFire(2.0);
                }
            } else {
                moveAngle = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0)
                        + moveOrientation * 0.6;
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 135.0, 24.0, 100.0);
            execute();
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
        if (!isTeammate(e.getName())) {
            lastHitAbsAngle = getHeadingRadians() + e.getBearingRadians();
            lastHitAngleTime = getTime();
        }
    }

    @Override
    public void onHitRobot(HitRobotEvent e) {
        super.onHitRobot(e);
        if (!isTeammate(e.getName())) {
            lastHitAbsAngle = getHeadingRadians() + e.getBearingRadians();
            lastHitAngleTime = getTime();
            setTurnGunRightRadians(Utils.normalRelativeAngle(lastHitAbsAngle - getGunHeadingRadians()));
            if (getGunHeat() == 0.0 && getEnergy() > 3.5) {
                setFire(3.0);
            }
        }
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectTacticalHostile(), Color.RED);
    }
}
