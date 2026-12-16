package army.legends;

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
 * Multi-Target Opportunist: switches lock immediately onto whichever nearby bot just fired
 * to punish gun-heat cooldowns while weaving with anti-gravity.
 */
public class HydraHead extends ArmyBotBase {
    private String recentShooter;
    private long shooterExpiry = -1;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(20, 120, 90), new Color(100, 255, 120), Color.GREEN, Color.GREEN);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectHydraTarget();
            double moveAngle = GeoMath.computeAntiGravityAngle(
                    getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                    getAllEnemies(), 4200.0, 22000.0);

            if (target != null) {
                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.065, true);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 145.0, 24.0, 110.0);
            updateRadar(target);
            execute();
        }
    }

    private EnemySnapshot selectHydraTarget() {
        if (recentShooter != null && getTime() <= shooterExpiry) {
            EnemySnapshot s = getEnemy(recentShooter);
            if (s != null && s.alive && !s.teammate && s.distance < 360.0) {
                return s;
            }
        }
        return selectTacticalHostile();
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        super.onScannedRobot(e);
        EnemySnapshot snap = getEnemy(e.getName());
        if (snap != null && !snap.teammate && snap.detectBulletEnergyDrop() > 0.0) {
            recentShooter = e.getName();
            shooterExpiry = getTime() + 18L;
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectHydraTarget(), Color.GREEN);
    }
}
