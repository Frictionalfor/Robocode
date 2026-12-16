package army.tactical;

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
 * Unpredictable stop-start Phantom Stepper: alternates 10-tick pauses with sudden
 * 8.0-speed diagonal bursts triggered by enemy energy drops.
 */
public class GhostWalker extends ArmyBotBase {
    private long phaseEndTime = 0;
    private boolean bursting = false;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(190, 225, 255), Color.DARK_GRAY, Color.WHITE, Color.CYAN);
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectClosestHostile();
            if (getTime() >= phaseEndTime) {
                bursting = !bursting;
                phaseEndTime = getTime() + (bursting ? 16L : 10L);
            }

            if (target != null) {
                if (bursting) {
                    setMaxVelocity(8.0);
                    double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                    GeoMath.moveSmoothToward(
                            this, bearing + moveOrientation * (Math.PI / 2.2),
                            moveOrientation, 145.0, 24.0, 115.0);
                } else {
                    setMaxVelocity(0.0);
                    setAhead(0.0);
                }
                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.06, true);
            } else {
                setMaxVelocity(8.0);
                GeoMath.moveSmoothToward(
                        this, GeoMath.angleBetween(getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0),
                        moveOrientation, 140.0, 24.0, 90.0);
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
            bursting = true;
            phaseEndTime = getTime() + 14L;
            if (Math.random() < 0.5) {
                moveOrientation = -moveOrientation;
            }
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        bursting = true;
        phaseEndTime = getTime() + 18L;
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), Color.CYAN);
    }
}
