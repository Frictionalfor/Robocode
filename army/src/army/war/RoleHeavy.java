package army.war;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.SquadMessage;
import robocode.HitRobotEvent;
import robocode.ScannedRobotEvent;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Team Heavy role: armored frontline brawler holding 190-250 px engagement range,
 * unleashing 3.0-power shells while screening enemy rushers and preventing friendly fire.
 */
public abstract class RoleHeavy extends ArmyBotBase {
    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            broadcastAllyPos();
            EnemySnapshot target = selectClosestHostile();
            double moveAngle;

            if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                boolean shouldRam = target.distance < 120.0 && target.energy < getEnergy() * 0.85;
                if (shouldRam) {
                    moveAngle = bearing;
                } else {
                    double radialBias = GeoMath.clamp((target.distance - 210.0) / 220.0, -0.5, 0.7);
                    moveAngle = bearing + moveOrientation * (Math.PI / 2.0 - radialBias);
                }

                double power = (target.distance < 270.0) ? 3.0 : 2.3;
                if (getEnergy() < 16.0) {
                    power = 1.2;
                }
                aimAndFire(target, power, 0.09, false);
            } else {
                moveAngle = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0);
            }

            moveAngle = applyAllySeparation(moveAngle);
            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 130.0, 24.0, 95.0);
            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        super.onScannedRobot(e);
        EnemySnapshot snap = getEnemy(e.getName());
        if (snap != null && !snap.teammate) {
            broadcastEnemy(SquadMessage.Type.PRIORITY_KILL, snap);
        }
    }

    @Override
    public void onHitRobot(HitRobotEvent e) {
        super.onHitRobot(e);
        if (!isAlly(e.getName())) {
            double absAngle = getHeadingRadians() + e.getBearingRadians();
            double gunTurn = Utils.normalRelativeAngle(absAngle - getGunHeadingRadians());
            setTurnGunRightRadians(gunTurn);
            if (getGunHeat() == 0.0 && getEnergy() > 3.5
                    && !isFriendlyInLineOfFire(absAngle, 45.0, 3.0)) {
                setFire(3.0);
            }
        }
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), Color.ORANGE);
    }
}
