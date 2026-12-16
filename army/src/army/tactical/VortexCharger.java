package army.tactical;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import robocode.HitRobotEvent;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Closing-Vortex Rammer: spirals inward around the closest target and unleashes
 * point-blank 3.0-power blasts on contact.
 */
public class VortexCharger extends ArmyBotBase {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(210, 45, 35), Color.BLACK, Color.RED, Color.RED);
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
                double spiral = target.distance > 180.0 ? Math.toRadians(38.0) : Math.toRadians(15.0);
                GeoMath.moveSmoothToward(
                        this, bearing + moveOrientation * spiral, moveOrientation, 120.0, 22.0, 130.0);
                double power = target.distance < 220.0 ? 3.0 : 1.8;
                aimAndFire(target, power, 0.10, false);
            } else {
                GeoMath.moveSmoothToward(
                        this, getHeadingRadians() + 0.2, 1, 120.0, 22.0, 100.0);
            }

            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onHitRobot(HitRobotEvent e) {
        super.onHitRobot(e);
        if (!isAlly(e.getName())) {
            double absAngle = getHeadingRadians() + e.getBearingRadians();
            setTurnGunRightRadians(Utils.normalRelativeAngle(absAngle - getGunHeadingRadians()));
            if (getGunHeat() == 0.0 && getEnergy() > 3.5) {
                setFire(3.0);
            }
        }
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), Color.RED);
    }
}
