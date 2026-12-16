package army.cyber;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Adrenaline Bruiser: peppers foes with fast 1.3-power shots when healthy (> 55 HP),
 * then enters Overdrive (< 40 HP) firing 3.0-power desperation haymakers.
 */
public class OverdriveBruiser extends ArmyBotBase {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(230, 110, 0), Color.BLACK, Color.ORANGE, Color.ORANGE);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectClosestHostile();
            double moveAngle;

            if (target != null) {
                boolean overdrive = getEnergy() < 40.0;
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                double desiredRange = overdrive ? 160.0 : 250.0;
                double distAdjust = GeoMath.clamp((target.distance - desiredRange) / 240.0, -0.45, 0.55);
                moveAngle = bearing + moveOrientation * (Math.PI / 2.0 - distAdjust);

                double power = overdrive ? 3.0 : (target.distance < 200.0 ? 2.2 : 1.3);
                aimAndFire(target, power, 0.08, true);
            } else {
                moveAngle = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 140.0, 24.0, 110.0);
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
        drawTargetLine(g, selectClosestHostile(), Color.ORANGE);
    }
}
