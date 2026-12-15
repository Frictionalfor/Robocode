package army.vip;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.SquadMessage;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;
import java.io.IOException;

/**
 * High-value VIP Convoy: slow defensive target guarded by {@link VipGuard} units.
 * Broadcasts its live position every 2 ticks and fires light warning shots when pressured.
 */
public class VipConvoy extends ArmyBotBase {
    @Override
    protected void configureColors() {
        applyFactionColors(Color.WHITE, new Color(255, 200, 0), Color.YELLOW, Color.YELLOW);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(4.4);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            broadcastAllyPos();
            if (getTeammates() != null && (getTime() % 2L) == 0L) {
                try {
                    broadcastMessage(new SquadMessage(
                            SquadMessage.Type.COMMANDER_POS, getName(),
                            getX(), getY(), getHeadingRadians(), getVelocity(), getEnergy(), getTime()));
                } catch (IOException ignored) {
                }
            }

            EnemySnapshot threat = selectClosestHostile();
            double moveAngle = GeoMath.computeAntiGravityAngle(
                    getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                    getAllEnemies(), 5500.0, 32000.0);

            if (threat != null && threat.distance < 320.0) {
                aimAndFire(threat, 0.7, 0.12, false);
            }

            moveAngle = applyAllySeparation(moveAngle);
            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 155.0, 30.0, 90.0);
            updateRadar(threat);
            execute();
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        g.setColor(Color.YELLOW);
        g.drawOval((int) getX() - 28, (int) getY() - 28, 56, 56);
        g.drawString("VIP", (int) getX() - 10, (int) getY() + 34);
        drawTargetLine(g, selectClosestHostile(), Color.YELLOW);
    }
}
