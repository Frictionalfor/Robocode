package army.squad;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.SquadMessage;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;
import java.io.IOException;

/**
 * Squad command unit. Sweeps the battlefield, designates priority focus-fire targets via
 * radio telemetry, and broadcasts its own position so escort units can screen incoming threats.
 */
public class CommanderLead extends ArmyBotBase {
    private long nextPriorityBroadcast = 0;
    private long nextPosBroadcast = 0;

    @Override
    protected void configureColors() {
        setBodyColor(new Color(20, 70, 200));
        setGunColor(Color.WHITE);
        setRadarColor(Color.CYAN);
        setBulletColor(Color.WHITE);
        setScanColor(Color.CYAN);
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectSquadTarget();
            if (target != null && getTime() >= nextPriorityBroadcast) {
                broadcastEnemy(SquadMessage.Type.PRIORITY_KILL, target);
                nextPriorityBroadcast = getTime() + 2;
            }

            if (getTeammates() != null && getTime() >= nextPosBroadcast) {
                try {
                    broadcastMessage(new SquadMessage(
                            SquadMessage.Type.COMMANDER_POS, getName(),
                            getX(), getY(), getHeadingRadians(), getVelocity(), getEnergy(), getTime()));
                } catch (IOException ignored) {
                }
                nextPosBroadcast = getTime() + 4;
            }

            double moveAngle = GeoMath.computeAntiGravityAngle(
                    getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                    getAllEnemies(), 4200.0, 22000.0);

            if (target != null) {
                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.07, true);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 145.0, 24.0, 100.0);
            updateRadar(target);
            execute();
        }
    }

    private EnemySnapshot selectSquadTarget() {
        EnemySnapshot best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (EnemySnapshot e : getAllEnemies()) {
            if (!e.alive || e.teammate) {
                continue;
            }
            double dist = GeoMath.distance(getX(), getY(), e.x, e.y);
            double score = e.energy * 3.5 + dist * 0.85;
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectSquadTarget(), Color.WHITE);
    }
}
