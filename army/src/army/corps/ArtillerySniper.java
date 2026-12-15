package army.corps;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import robocode.HitByBulletEvent;
import robocode.ScannedRobotEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Long-range precision artillery tank. Uses anti-gravity spacing to maintain standoff range
 * and fires heavy shells with virtual-gun selection only when gun alignment is tight.
 */
public class ArtillerySniper extends ArmyBotBase {
    private long nextReversal = 0;

    @Override
    protected void configureColors() {
        setBodyColor(new Color(55, 65, 75));
        setGunColor(new Color(230, 190, 40));
        setRadarColor(Color.YELLOW);
        setBulletColor(Color.YELLOW);
        setScanColor(new Color(255, 220, 100));
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectTacticalHostile();
            double moveAngle = GeoMath.computeAntiGravityAngle(
                    getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                    getAllEnemies(), 3500.0, 26000.0);

            if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                if (target.distance > 420.0) {
                    // Orbit smoothly at long range instead of rushing in
                    double orbit = bearing + moveOrientation * (Math.PI / 2.0);
                    moveAngle = Math.atan2(
                            Math.sin(orbit) * 0.5 + Math.sin(moveAngle) * 0.5,
                            Math.cos(orbit) * 0.5 + Math.cos(moveAngle) * 0.5);
                }
                if (getTime() >= nextReversal) {
                    moveOrientation = -moveOrientation;
                    nextReversal = getTime() + 26 + (long) (Math.random() * 18);
                }

                double power = (target.distance < 250.0) ? 3.0
                        : (getEnergy() > 35.0 ? 2.1 : 1.3);
                if (target.energy < 10.0) {
                    power = Math.max(0.2, Math.min(power, (target.energy + 0.1) / 4.0));
                }
                aimAndFire(target, power, 0.055, true);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 150.0, 24.0, 100.0);
            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        super.onScannedRobot(e);
        EnemySnapshot snap = getEnemy(e.getName());
        if (snap != null && !snap.teammate && snap.detectBulletEnergyDrop() > 0 && snap.distance < 400.0) {
            moveOrientation = -moveOrientation;
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectTacticalHostile(), Color.YELLOW);
    }
}
