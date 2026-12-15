package army.special;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Closing-Vortex Duelist: orbits opponents along an inward-tightening spiral into
 * 160-210 px broadside range while unleashing heavy 2.7-power Virtual-Gun fire.
 */
public class SpiralPredator extends ArmyBotBase {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(0, 120, 95), new Color(100, 255, 180), Color.GREEN, Color.GREEN);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectClosestHostile();
            double moveAngle;

            if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                double approachDeg = target.distance > 300.0 ? 55.0 : (target.distance > 180.0 ? 74.0 : 92.0);
                moveAngle = bearing + moveOrientation * Math.toRadians(approachDeg);

                double power = target.distance < 240.0 ? 2.7 : 1.9;
                if (getEnergy() < 18.0) {
                    power = 1.1;
                }
                aimAndFire(target, power, 0.08, true);
            } else {
                moveAngle = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 140.0, 24.0, 115.0);
            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), Color.GREEN);
    }
}
