package army.corps;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import robocode.HitRobotEvent;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Heavy armored frontline bruiser. Pushes into close-medium range (170-250 px) to unleash
 * 3.0-power broadsides and aggressively rams weakened opponents.
 */
public class JuggernautHeavy extends ArmyBotBase {
    @Override
    protected void configureColors() {
        setBodyColor(new Color(140, 20, 20));
        setGunColor(Color.BLACK);
        setRadarColor(Color.RED);
        setBulletColor(new Color(255, 80, 0));
        setScanColor(Color.RED);
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectClosestHostile();
            double moveAngle;

            if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                boolean shouldRam = target.distance < 130.0 && target.energy < getEnergy() * 0.8;
                if (shouldRam) {
                    moveAngle = bearing;
                } else {
                    // Close into optimal brawl distance (200 px) while strafing
                    double radialBias = GeoMath.clamp((target.distance - 200.0) / 220.0, -0.55, 0.75);
                    moveAngle = bearing + moveOrientation * (Math.PI / 2.0 - radialBias);
                }

                double power = target.distance < 260.0 ? 3.0 : 2.2;
                if (getEnergy() < 15.0) {
                    power = 1.2;
                }
                aimAndFire(target, power, 0.10, false);
            } else {
                moveAngle = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 130.0, 24.0, 90.0);
            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onHitRobot(HitRobotEvent e) {
        super.onHitRobot(e);
        if (!isTeammate(e.getName())) {
            double gunTurn = Utils.normalRelativeAngle(
                    getHeadingRadians() + e.getBearingRadians() - getGunHeadingRadians());
            setTurnGunRightRadians(gunTurn);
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
