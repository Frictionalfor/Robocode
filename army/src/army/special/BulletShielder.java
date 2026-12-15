package army.special;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;
import robocode.Rules;
import robocode.ScannedRobotEvent;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Active Point-Defense Tank: detects incoming enemy shots and fires 0.1-power intercept
 * rounds along the enemy's firing line to collide with bullets mid-air, alternating with
 * standard offensive fire.
 */
public class BulletShielder extends ArmyBotBase {
    private long interceptExpiryTime = -1;
    private double interceptAngle = 0.0;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(45, 160, 190), new Color(255, 225, 90), Color.WHITE, Color.YELLOW);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectClosestHostile();
            double moveAngle = GeoMath.computeAntiGravityAngle(
                    getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                    getAllEnemies(), 4200.0, 20000.0);

            if (getTime() <= interceptExpiryTime) {
                setTurnGunRightRadians(Utils.normalRelativeAngle(interceptAngle - getGunHeadingRadians()));
                if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) <= 0.08
                        && getEnergy() > 0.5) {
                    setFire(0.1);
                    interceptExpiryTime = -1;
                }
            } else if (target != null) {
                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.07, true);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 145.0, 24.0, 105.0);
            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        super.onScannedRobot(e);
        EnemySnapshot snap = getEnemy(e.getName());
        if (snap != null && !snap.teammate) {
            double drop = snap.detectBulletEnergyDrop();
            if (drop > 0.0 && snap.distance > 120.0 && snap.distance < 480.0) {
                // Aim a fast 0.1-power bullet (speed 19.7) directly toward the incoming shot line
                double enemyToMe = GeoMath.angleBetween(snap.x, snap.y, getX(), getY());
                double enemyBulletSpeed = Rules.getBulletSpeed(drop);
                double interceptDist = snap.distance * (19.7 / (19.7 + enemyBulletSpeed));
                double meetX = getX() + Math.sin(enemyToMe + Math.PI) * interceptDist;
                double meetY = getY() + Math.cos(enemyToMe + Math.PI) * interceptDist;
                interceptAngle = GeoMath.angleBetween(getX(), getY(), meetX, meetY);
                interceptExpiryTime = getTime() + 4L;
            }
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), Color.YELLOW);
    }
}
