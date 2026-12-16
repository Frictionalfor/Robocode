package army.cyber;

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
 * Multi-Echo Radar Duelist: reacts immediately to enemy velocity changes and alternates
 * perpendicular orbit spacing with Virtual-Gun selection.
 */
public class EchoTracker extends ArmyBotBase {
    private double prevTargetVel = 0.0;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(0, 145, 195), Color.WHITE, Color.CYAN, Color.CYAN);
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
                double distAdjust = GeoMath.clamp((target.distance - 245.0) / 260.0, -0.45, 0.45);
                moveAngle = bearing + moveOrientation * (Math.PI / 2.0 - distAdjust);

                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.06, true);
            } else {
                moveAngle = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 145.0, 24.0, 110.0);
            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        super.onScannedRobot(e);
        EnemySnapshot snap = getEnemy(e.getName());
        if (snap != null && !snap.teammate) {
            if (Math.abs(snap.velocity - prevTargetVel) > 2.0 && Math.random() < 0.4) {
                moveOrientation = -moveOrientation;
            }
            prevTargetVel = snap.velocity;
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), Color.CYAN);
    }
}
