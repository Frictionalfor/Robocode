package army.corps;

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
 * Fast light scout that sweeps the battlefield, dodges enemy fire with agile reversals,
 * harasses targets with low-cost rapid shots, and broadcasts enemy telemetry to squadmates.
 */
public class ReconScout extends ArmyBotBase {
    private long nextJitterTime = 0;

    @Override
    protected void configureColors() {
        setBodyColor(new Color(0, 190, 255));
        setGunColor(new Color(0, 90, 180));
        setRadarColor(Color.WHITE);
        setBulletColor(Color.CYAN);
        setScanColor(Color.CYAN);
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
                double antiGrav = GeoMath.computeAntiGravityAngle(
                        getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                        getAllEnemies(), 4500.0, 12000.0);
                // Blend perpendicular evasion with anti-gravity spacing
                double strafe = bearing + moveOrientation * (Math.PI / 2.0 + 0.15);
                if (target.distance < 260.0) {
                    strafe += moveOrientation * 0.35;
                }
                moveAngle = Math.atan2(
                        Math.sin(strafe) * 0.65 + Math.sin(antiGrav) * 0.35,
                        Math.cos(strafe) * 0.65 + Math.cos(antiGrav) * 0.35);

                if (getTime() >= nextJitterTime) {
                    if (Math.random() < 0.35) {
                        moveOrientation = -moveOrientation;
                    }
                    nextJitterTime = getTime() + 14 + (long) (Math.random() * 14);
                }

                double power = Math.min(1.4, TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy));
                aimAndFire(target, power, 0.14, true);
            } else {
                moveAngle = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 140.0, 26.0, 120.0);
            updateRadar(target);
            execute();
        }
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
        drawTargetLine(g, selectClosestHostile(), Color.CYAN);
    }
}
