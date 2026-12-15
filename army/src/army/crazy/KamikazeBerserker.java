package army.crazy;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.HitRobotEvent;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Unhinged full-throttle rammer. Charges the nearest enemy with sinusoidal micro-jukes,
 * slams into them, and unloads point-blank 3.0-power blasts.
 */
public class KamikazeBerserker extends ArmyBotBase {
    @Override
    protected void configureColors() {
        setBodyColor(new Color(220, 0, 140));
        setGunColor(Color.RED);
        setRadarColor(Color.YELLOW);
        setBulletColor(Color.MAGENTA);
        setScanColor(Color.RED);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectClosestHostile();
            if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                // Weave slightly while charging so linear predictive guns miss on approach
                double weave = target.distance > 110.0 ? Math.sin(getTime() * 0.32) * 0.35 : 0.0;
                GeoMath.moveSmoothToward(this, bearing + weave, moveOrientation, 100.0, 20.0, 150.0);

                double power = target.distance < 220.0 ? 3.0 : 1.6;
                double aimAngle = TargetingEngine.linearAim(
                        getX(), getY(), target, power, getBattleFieldWidth(), getBattleFieldHeight());
                setTurnGunRightRadians(Utils.normalRelativeAngle(aimAngle - getGunHeadingRadians()));

                if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) < 0.20
                        && getEnergy() > 0.6) {
                    setFire(Math.min(power, getEnergy() - 0.1));
                }
            } else {
                GeoMath.moveSmoothToward(
                        this, getHeadingRadians() + 0.25, 1, 100.0, 20.0, 100.0);
            }

            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onHitRobot(HitRobotEvent e) {
        if (!isTeammate(e.getName())) {
            double gunTurn = Utils.normalRelativeAngle(
                    getHeadingRadians() + e.getBearingRadians() - getGunHeadingRadians());
            setTurnGunRightRadians(gunTurn);
            if (getGunHeat() == 0.0 && getEnergy() > 0.5) {
                setFire(Math.min(3.0, getEnergy() - 0.1));
            }
            // Keep pressing the ram!
            setAhead(50.0);
        } else {
            super.onHitRobot(e);
        }
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), Color.MAGENTA);
    }
}
