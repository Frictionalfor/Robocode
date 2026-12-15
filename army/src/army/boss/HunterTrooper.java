package army.boss;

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
 * Pack hunter tank for 5v1 Boss Battles. All 5 HunterTroopers belong to one team,
 * share target telemetry, avoid friendly fire, and exclusively hunt the BigBull boss.
 */
public class HunterTrooper extends ArmyBotBase {
    private long nextTurnFlip = 0;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(70, 105, 55), new Color(190, 200, 140), Color.GREEN, Color.YELLOW);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(5.2);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            broadcastAllyPos();
            EnemySnapshot boss = selectClosestHostile();
            double moveAngle;

            if (boss != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), boss.x, boss.y);
                double radialBias = GeoMath.clamp((boss.distance - 230.0) / 250.0, -0.45, 0.65);
                moveAngle = bearing + moveOrientation * (Math.PI / 2.0 - radialBias);

                if (getTime() >= nextTurnFlip) {
                    if (Math.random() < 0.2) {
                        moveOrientation = -moveOrientation;
                    }
                    nextTurnFlip = getTime() + 45 + (long) (Math.random() * 25);
                }

                double power = boss.distance < 190.0 ? 1.1 : 0.8;
                if (getEnergy() < 15.0) {
                    power = 0.5;
                }
                double aimAngle = TargetingEngine.headOnAim(getX(), getY(), boss.x, boss.y);
                double gunTurn = robocode.util.Utils.normalRelativeAngle(aimAngle - getGunHeadingRadians());
                setTurnGunRightRadians(gunTurn);
                if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) <= 0.08
                        && getEnergy() > power + 0.1
                        && (getTime() % 4L) == 0L
                        && !isFriendlyInLineOfFire(aimAngle, boss.distance, power)) {
                    setFire(power);
                }
            } else {
                moveAngle = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0);
            }

            moveAngle = applyAllySeparation(moveAngle);
            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 140.0, 24.0, 100.0);
            updateRadar(boss);
            execute();
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        super.onScannedRobot(e);
        EnemySnapshot snap = getEnemy(e.getName());
        if (snap != null && !snap.teammate) {
            broadcastEnemy(SquadMessage.Type.TARGET_LOCK, snap);
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        // Grunts hold formation instead of twitch-dodging every hit
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), Color.GREEN);
    }
}
