package army.crazy;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.ScannedRobotEvent;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * High-speed perimeter wall-hugger that races along the outer edges, executes sharp corner turns,
 * and snaps instant direction reversals whenever an enemy fires.
 */
public class WallPhantom extends ArmyBotBase {
    private static final double WALL_TRACK_MARGIN = 34.0;
    private int cornerIndex = 0;

    @Override
    protected void configureColors() {
        setBodyColor(Color.BLACK);
        setGunColor(new Color(0, 255, 100));
        setRadarColor(new Color(0, 255, 100));
        setBulletColor(Color.GREEN);
        setScanColor(Color.GREEN);
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        double w = getBattleFieldWidth();
        double h = getBattleFieldHeight();
        double[][] corners = new double[][]{
                {WALL_TRACK_MARGIN, h - WALL_TRACK_MARGIN},
                {w - WALL_TRACK_MARGIN, h - WALL_TRACK_MARGIN},
                {w - WALL_TRACK_MARGIN, WALL_TRACK_MARGIN},
                {WALL_TRACK_MARGIN, WALL_TRACK_MARGIN}
        };

        // Pick closest corner initially
        double bestDist = Double.POSITIVE_INFINITY;
        for (int i = 0; i < 4; i++) {
            double d = GeoMath.distance(getX(), getY(), corners[i][0], corners[i][1]);
            if (d < bestDist) {
                bestDist = d;
                cornerIndex = i;
            }
        }

        while (true) {
            double[] wp = corners[cornerIndex];
            if (GeoMath.distance(getX(), getY(), wp[0], wp[1]) < 45.0) {
                cornerIndex = (cornerIndex + moveOrientation + 4) % 4;
                wp = corners[cornerIndex];
            }

            double moveAngle = GeoMath.angleBetween(getX(), getY(), wp[0], wp[1]);
            GeoMath.setBackAsFront(this, moveAngle, 120.0);

            EnemySnapshot target = selectClosestHostile();
            if (target != null) {
                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.08, true);
            }

            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        super.onScannedRobot(e);
        EnemySnapshot snap = getEnemy(e.getName());
        if (snap != null && !snap.teammate && snap.detectBulletEnergyDrop() > 0) {
            moveOrientation = -moveOrientation;
            cornerIndex = (cornerIndex + moveOrientation + 4) % 4;
        }
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), Color.GREEN);
    }
}
