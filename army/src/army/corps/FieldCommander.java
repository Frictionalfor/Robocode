package army.corps;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.SquadMessage;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Adaptive tactical officer that fights effectively in melee or 1v1 duels and broadcasts
 * coordinated priority-kill orders to allied army units.
 */
public class FieldCommander extends ArmyBotBase {
    private long nextOrderBroadcast = 0;
    private long nextShuffle = 0;

    @Override
    protected void configureColors() {
        setBodyColor(new Color(30, 130, 60));
        setGunColor(new Color(220, 200, 50));
        setRadarColor(Color.GREEN);
        setBulletColor(Color.GREEN);
        setScanColor(Color.GREEN);
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectTacticalHostile();
            if (target != null && getTime() >= nextOrderBroadcast) {
                broadcastEnemy(SquadMessage.Type.PRIORITY_KILL, target);
                nextOrderBroadcast = getTime() + 3;
            }

            double moveAngle;
            if (getOthers() > 2 || target == null) {
                moveAngle = GeoMath.computeAntiGravityAngle(
                        getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                        getAllEnemies(), 4000.0, 18000.0);
            } else {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                double desiredDist = 280.0;
                double distAdjust = GeoMath.clamp((target.distance - desiredDist) / 300.0, -0.45, 0.45);
                moveAngle = bearing + moveOrientation * (Math.PI / 2.0 - distAdjust);
            }

            if (getTime() >= nextShuffle) {
                if (Math.random() < 0.45) {
                    moveOrientation = -moveOrientation;
                }
                nextShuffle = getTime() + 18 + (long) (Math.random() * 14);
            }

            if (target != null) {
                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.08, true);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 145.0, 24.0, 100.0);
            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectTacticalHostile(), Color.GREEN);
    }
}
