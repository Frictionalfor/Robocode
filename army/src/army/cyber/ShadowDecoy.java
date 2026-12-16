package army.cyber;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.ScannedRobotEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Wall-Bounce Trickster: patrols the outer perimeter at max speed and reverses
 * sharply on enemy energy drops to dodge across corners.
 */
public class ShadowDecoy extends ArmyBotBase {
    private static final double MARGIN = 36.0;
    private int wpIndex = 0;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(28, 28, 36), new Color(180, 120, 255), Color.MAGENTA, Color.PINK);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        double w = getBattleFieldWidth();
        double h = getBattleFieldHeight();
        double[][] track = new double[][]{
                {MARGIN, h / 2.0}, {w / 2.0, h - MARGIN},
                {w - MARGIN, h / 2.0}, {w / 2.0, MARGIN}
        };

        while (true) {
            double[] wp = track[wpIndex];
            if (GeoMath.distance(getX(), getY(), wp[0], wp[1]) < 55.0) {
                wpIndex = (wpIndex + moveOrientation + 4) % 4;
                wp = track[wpIndex];
            }
            GeoMath.setBackAsFront(this, GeoMath.angleBetween(getX(), getY(), wp[0], wp[1]), 115.0);

            EnemySnapshot target = selectClosestHostile();
            if (target != null) {
                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.075, true);
            }

            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        super.onScannedRobot(e);
        EnemySnapshot snap = getEnemy(e.getName());
        if (snap != null && !snap.teammate && snap.detectBulletEnergyDrop() > 0.0) {
            moveOrientation = -moveOrientation;
            wpIndex = (wpIndex + moveOrientation + 4) % 4;
        }
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), Color.PINK);
    }
}
