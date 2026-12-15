package army.vip;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.SquadMessage;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;
import robocode.MessageEvent;
import robocode.ScannedRobotEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * VIP Bodyguard: maintains a protective 115-165 px screen around {@link VipConvoy},
 * intercepts the Assassin closest to the VIP, and strictly prevents friendly fire.
 */
public class VipGuard extends ArmyBotBase {
    private double vipX = -1.0;
    private double vipY = -1.0;
    private long vipSeenTime = -100;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(25, 85, 200), Color.WHITE, Color.CYAN, Color.CYAN);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            broadcastAllyPos();
            EnemySnapshot target = selectInterceptorTarget();
            double moveAngle;

            boolean hasVip = vipX >= 0 && (getTime() - vipSeenTime) <= 20L;
            if (hasVip) {
                double toVip = GeoMath.angleBetween(getX(), getY(), vipX, vipY);
                double distVip = GeoMath.distance(getX(), getY(), vipX, vipY);
                if (distVip > 175.0) {
                    moveAngle = toVip;
                } else if (target != null && GeoMath.distance(vipX, vipY, target.x, target.y) < 260.0) {
                    // Interpose directly between VIP and the charging assassin
                    double vipToThreat = GeoMath.angleBetween(vipX, vipY, target.x, target.y);
                    double guardX = vipX + Math.sin(vipToThreat) * 115.0;
                    double guardY = vipY + Math.cos(vipToThreat) * 115.0;
                    moveAngle = GeoMath.angleBetween(getX(), getY(), guardX, guardY);
                } else {
                    moveAngle = toVip + moveOrientation * (Math.PI / 2.0 - 0.1);
                }
            } else if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                moveAngle = bearing + moveOrientation * (Math.PI / 2.0);
            } else {
                moveAngle = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0);
            }

            if (target != null) {
                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.085, true);
            }

            moveAngle = applyAllySeparation(moveAngle);
            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 140.0, 24.0, 105.0);
            updateRadar(target);
            execute();
        }
    }

    private EnemySnapshot selectInterceptorTarget() {
        boolean hasVip = vipX >= 0 && (getTime() - vipSeenTime) <= 20L;
        if (!hasVip) {
            return selectClosestHostile();
        }
        EnemySnapshot best = null;
        double bestDistToVip = Double.POSITIVE_INFINITY;
        for (EnemySnapshot e : getAllEnemies()) {
            if (!e.alive || e.teammate) {
                continue;
            }
            double distToVip = GeoMath.distance(vipX, vipY, e.x, e.y);
            if (distToVip < bestDistToVip) {
                bestDistToVip = distToVip;
                best = e;
            }
        }
        return best;
    }

    @Override
    public void onMessageReceived(MessageEvent e) {
        super.onMessageReceived(e);
        if (e.getMessage() instanceof SquadMessage) {
            SquadMessage msg = (SquadMessage) e.getMessage();
            if (msg.type == SquadMessage.Type.COMMANDER_POS) {
                vipX = msg.targetX;
                vipY = msg.targetY;
                vipSeenTime = msg.time;
            }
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
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectInterceptorTarget(), Color.CYAN);
    }
}
