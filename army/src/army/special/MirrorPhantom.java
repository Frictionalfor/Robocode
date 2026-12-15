package army.special;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/**
 * Battlefield Mirror Tank: mirrors its primary target's coordinates across the arena center
 * to maintain maximum diagonal separation while firing circular predictive shots.
 */
public class MirrorPhantom extends ArmyBotBase {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(200, 200, 215), new Color(40, 40, 60), Color.WHITE, Color.LIGHT_GRAY);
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
                double mirrorX = getBattleFieldWidth() - target.x;
                double mirrorY = getBattleFieldHeight() - target.y;
                Point2D.Double anchor = GeoMath.clampToField(
                        mirrorX, mirrorY, 44.0, getBattleFieldWidth(), getBattleFieldHeight());
                double distMirror = GeoMath.distance(getX(), getY(), anchor.x, anchor.y);
                double toMirror = GeoMath.angleBetween(getX(), getY(), anchor.x, anchor.y);

                if (distMirror > 65.0) {
                    moveAngle = toMirror;
                } else {
                    moveAngle = toMirror + moveOrientation * (Math.PI / 2.0);
                }

                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.06, false);
            } else {
                moveAngle = GeoMath.angleBetween(
                        getX(), getY(), getBattleFieldWidth() / 2.0, getBattleFieldHeight() / 2.0);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 145.0, 26.0, 110.0);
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
        drawTargetLine(g, selectClosestHostile(), Color.LIGHT_GRAY);
    }
}
