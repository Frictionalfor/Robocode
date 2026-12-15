package army.squad;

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
 * Escort vanguard and backup spotter. Patrols near {@link CommanderLead} to intercept
 * close-range rammers and keeps radio target locks flowing to allied Droids.
 */
public class EscortVanguard extends ArmyBotBase {
    private double commanderX = -1.0;
    private double commanderY = -1.0;
    private long commanderSeenTime = -100;

    @Override
    protected void configureColors() {
        setBodyColor(new Color(0, 175, 175));
        setGunColor(Color.WHITE);
        setRadarColor(Color.WHITE);
        setBulletColor(Color.CYAN);
        setScanColor(Color.WHITE);
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectInterceptTarget();
            double moveAngle;

            boolean hasCommander = commanderX >= 0 && (getTime() - commanderSeenTime) <= 25;
            if (hasCommander) {
                double toCmd = GeoMath.angleBetween(getX(), getY(), commanderX, commanderY);
                double distCmd = GeoMath.distance(getX(), getY(), commanderX, commanderY);
                if (distCmd > 230.0) {
                    moveAngle = toCmd;
                } else {
                    // Orbit smoothly around the commander as a protective screen
                    moveAngle = toCmd + moveOrientation * (Math.PI / 2.0 - 0.15);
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
                aimAndFire(target, power, 0.08, true);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 140.0, 24.0, 100.0);
            updateRadar(target);
            execute();
        }
    }

    private EnemySnapshot selectInterceptTarget() {
        boolean hasCommander = commanderX >= 0 && (getTime() - commanderSeenTime) <= 25;
        if (!hasCommander) {
            return selectTacticalHostile();
        }
        EnemySnapshot best = null;
        double bestDistToCmd = Double.POSITIVE_INFINITY;
        for (EnemySnapshot e : getAllEnemies()) {
            if (!e.alive || e.teammate) {
                continue;
            }
            double distToCmd = GeoMath.distance(commanderX, commanderY, e.x, e.y);
            if (distToCmd < bestDistToCmd) {
                bestDistToCmd = distToCmd;
                best = e;
            }
        }
        return best;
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
    public void onMessageReceived(MessageEvent e) {
        super.onMessageReceived(e);
        if (e.getMessage() instanceof SquadMessage) {
            SquadMessage msg = (SquadMessage) e.getMessage();
            if (msg.type == SquadMessage.Type.COMMANDER_POS) {
                commanderX = msg.targetX;
                commanderY = msg.targetY;
                commanderSeenTime = msg.time;
            }
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectInterceptTarget(), Color.CYAN);
    }
}
