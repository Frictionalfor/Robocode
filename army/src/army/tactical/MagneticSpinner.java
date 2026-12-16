package army.tactical;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Magnetic Spin-Tank: sweeps in tight variable-radius curves with wall smoothing
 * while aiming an independent Virtual-Gun turret.
 */
public class MagneticSpinner extends ArmyBotBase {
    private long nextCurveChange = 0;
    private double curveRate = 0.22;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(145, 55, 210), Color.CYAN, Color.MAGENTA, Color.MAGENTA);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            if (getTime() >= nextCurveChange) {
                curveRate = 0.14 + Math.random() * 0.18;
                nextCurveChange = getTime() + 18L;
            }
            double desired = getHeadingRadians() + moveOrientation * curveRate;
            GeoMath.moveSmoothToward(this, desired, moveOrientation, 150.0, 26.0, 110.0);

            EnemySnapshot target = selectClosestHostile();
            if (target != null) {
                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.07, true);
            }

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
        drawTargetLine(g, selectClosestHostile(), Color.MAGENTA);
    }
}
