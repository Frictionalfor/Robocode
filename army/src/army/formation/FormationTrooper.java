package army.formation;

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
import java.awt.geom.Point2D;

/**
 * Formation trooper that navigates to its commander-assigned geometric slot while weaving
 * around the anchor point, sharing telemetry, and enforcing zero friendly fire.
 */
public abstract class FormationTrooper extends ArmyBotBase {
    private Point2D.Double assignedSlot;
    private long slotTime = -100;

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(7.8);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            broadcastAllyPos();
            EnemySnapshot target = selectTacticalHostile();
            double moveAngle;

            boolean hasSlot = assignedSlot != null && (getTime() - slotTime) <= 25L;
            if (hasSlot) {
                double distSlot = GeoMath.distance(getX(), getY(), assignedSlot.x, assignedSlot.y);
                double toSlot = GeoMath.angleBetween(getX(), getY(), assignedSlot.x, assignedSlot.y);
                if (distSlot > 48.0) {
                    moveAngle = toSlot;
                } else {
                    // Micro-orbit around the slot so we hold formation without standing still
                    moveAngle = toSlot + moveOrientation * (Math.PI / 2.0);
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
            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 140.0, 24.0, 100.0);
            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onMessageReceived(MessageEvent e) {
        super.onMessageReceived(e);
        if (e.getMessage() instanceof SquadMessage) {
            SquadMessage msg = (SquadMessage) e.getMessage();
            if (msg.type == SquadMessage.Type.FORMATION_ORDER) {
                assignedSlot = new Point2D.Double(msg.targetX, msg.targetY);
                slotTime = msg.time;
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
        if (assignedSlot != null && (getTime() - slotTime) <= 25L) {
            g.setColor(new Color(0, 255, 180, 150));
            g.drawLine((int) getX(), (int) getY(), (int) assignedSlot.x, (int) assignedSlot.y);
            g.drawOval((int) assignedSlot.x - 10, (int) assignedSlot.y - 10, 20, 20);
        }
        drawTargetLine(g, selectTacticalHostile(), Color.CYAN);
    }
}
