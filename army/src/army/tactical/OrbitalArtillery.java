package army.tactical;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Long-Range Siege Lobber: maintains maximum safe perimeter standoff and fires
 * heavy 2.8-power circular shells only when alignment is razor tight (< 0.04 rad).
 */
public class OrbitalArtillery extends ArmyBotBase {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(65, 80, 95), new Color(255, 195, 40), Color.YELLOW, Color.ORANGE);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectTacticalHostile();
            double moveAngle = GeoMath.computeAntiGravityAngle(
                    getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                    getAllEnemies(), 4500.0, 30000.0);

            if (target != null) {
                double power = target.distance < 250.0 ? 3.0 : (getEnergy() > 30.0 ? 2.7 : 1.4);
                aimAndFire(target, power, 0.04, false);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 155.0, 26.0, 110.0);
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
        drawTargetLine(g, selectTacticalHostile(), Color.YELLOW);
    }
}
