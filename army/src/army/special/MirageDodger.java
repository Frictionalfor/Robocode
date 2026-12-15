package army.special;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;
import robocode.ScannedRobotEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Stop-and-Go Phase-Shift Dodger: holds zero velocity to bait linear/circular predictive guns,
 * then snaps into a full-speed 8.0 perpendicular dash the instant an enemy fires.
 */
public class MirageDodger extends ArmyBotBase {
    private long dashUntilTime = -1;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(140, 210, 255), Color.WHITE, Color.CYAN, Color.WHITE);
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectClosestHostile();
            boolean dashing = getTime() <= dashUntilTime;

            if (target != null) {
                if (dashing) {
                    setMaxVelocity(8.0);
                    double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                    double strafe = bearing + moveOrientation * (Math.PI / 2.0);
                    GeoMath.moveSmoothToward(this, strafe, moveOrientation, 145.0, 24.0, 120.0);
                } else {
                    setMaxVelocity(0.0);
                    setAhead(0.0);
                }

                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.06, true);
            } else {
                setMaxVelocity(8.0);
                double center = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0);
                GeoMath.moveSmoothToward(this, center, moveOrientation, 140.0, 24.0, 90.0);
            }

            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        super.onScannedRobot(e);
        EnemySnapshot snap = getEnemy(e.getName());
        if (snap != null && !snap.teammate && snap.detectBulletEnergyDrop() > 0.0) {
            if (Math.random() < 0.5) {
                moveOrientation = -moveOrientation;
            }
            dashUntilTime = getTime() + 14L;
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
        dashUntilTime = getTime() + 18L;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), Color.CYAN);
    }
}
