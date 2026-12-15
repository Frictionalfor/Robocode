package army.special;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;
import robocode.HitRobotEvent;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Split-Personality Hybrid: plays an evasive anti-gravity vulture in crowded melee,
 * then flips crimson into a relentless ramming berserker once <= 2 opponents remain.
 */
public class BerserkTwin extends ArmyBotBase {
    private boolean enraged = false;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(60, 90, 140), Color.WHITE, Color.CYAN, Color.CYAN);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            if (!enraged && getOthers() <= 2) {
                enraged = true;
                applyFactionColors(new Color(180, 15, 25), Color.RED, Color.YELLOW, Color.RED);
            }

            EnemySnapshot target = selectClosestHostile();
            double moveAngle;

            if (enraged && target != null) {
                moveAngle = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                aimAndFire(target, 3.0, 0.14, false);
            } else {
                moveAngle = GeoMath.computeAntiGravityAngle(
                        getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                        getAllEnemies(), 4500.0, 26000.0);
                if (target != null && (target.energy < 30.0 || target.distance < 250.0)) {
                    double power = TargetingEngine.chooseBulletPower(
                            target.distance, getEnergy(), target.energy);
                    aimAndFire(target, power, 0.07, true);
                }
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 145.0, 24.0, 115.0);
            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        if (!enraged) {
            moveOrientation = -moveOrientation;
        }
    }

    @Override
    public void onHitRobot(HitRobotEvent e) {
        super.onHitRobot(e);
        if (!isAlly(e.getName())) {
            double absAngle = getHeadingRadians() + e.getBearingRadians();
            setTurnGunRightRadians(Utils.normalRelativeAngle(absAngle - getGunHeadingRadians()));
            if (getGunHeat() == 0.0 && getEnergy() > 3.5) {
                setFire(3.0);
            }
        }
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), enraged ? Color.RED : Color.CYAN);
    }
}
