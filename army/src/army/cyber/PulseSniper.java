package army.cyber;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Energy-Conservation Pulse Sniper: holds fire on fast targets and strikes with
 * high-accuracy 2.6-power shells when an opponent slows (< 3.0 vel) or turns sharply.
 */
public class PulseSniper extends ArmyBotBase {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(15, 35, 65), new Color(0, 255, 170), Color.CYAN, Color.GREEN);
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
                    getAllEnemies(), 4200.0, 25000.0);

            if (target != null) {
                boolean highConfidence = Math.abs(target.velocity) < 3.0
                        || target.distance < 210.0
                        || target.energy < 22.0;
                double power = target.distance < 220.0 ? 3.0 : 2.4;
                if (highConfidence) {
                    aimAndFire(target, power, 0.045, true);
                } else {
                    aimAndFire(target, 0.9, 0.045, true);
                }
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 150.0, 25.0, 105.0);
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
