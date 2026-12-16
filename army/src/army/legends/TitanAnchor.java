package army.legends;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Heavy Center-Control Tank: claims and orbits the arena center (ideal for King of the Hill)
 * while firing heavy 2.6-3.0 power broadsides at challengers.
 */
public class TitanAnchor extends ArmyBotBase {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(165, 130, 35), Color.BLACK, Color.YELLOW, Color.YELLOW);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        double cx = getBattleFieldWidth() / 2.0;
        double cy = getBattleFieldHeight() / 2.0;

        while (true) {
            double distCenter = GeoMath.distance(getX(), getY(), cx, cy);
            double toCenter = GeoMath.angleBetween(getX(), getY(), cx, cy);
            double moveAngle = distCenter > 110.0
                    ? toCenter
                    : toCenter + moveOrientation * (Math.PI / 2.0);

            EnemySnapshot target = selectClosestHostile();
            if (target != null) {
                double power = target.distance < 250.0 ? 3.0 : 2.3;
                aimAndFire(target, power, 0.07, true);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 140.0, 24.0, 100.0);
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
        drawTargetLine(g, selectClosestHostile(), Color.YELLOW);
    }
}
