package army.crazy;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Bullet-curtain gunship that floods the arena with rapid low-energy sweeping fan shots
 * while maintaining mid-range perpendicular strafing.
 */
public class BulletHellSprayer extends ArmyBotBase {
    private int fanStep = 0;

    @Override
    protected void configureColors() {
        setBodyColor(new Color(255, 220, 0));
        setGunColor(new Color(210, 30, 0));
        setRadarColor(Color.RED);
        setBulletColor(Color.YELLOW);
        setScanColor(Color.ORANGE);
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectClosestHostile();
            double moveAngle = GeoMath.computeAntiGravityAngle(
                    getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                    getAllEnemies(), 3500.0, 14000.0);

            if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                double strafe = bearing + moveOrientation * (Math.PI / 2.0);
                moveAngle = Math.atan2(
                        Math.sin(strafe) * 0.6 + Math.sin(moveAngle) * 0.4,
                        Math.cos(strafe) * 0.6 + Math.cos(moveAngle) * 0.4);

                double sprayPower = getEnergy() > 18.0 ? 0.40 : 0.15;
                double baseAim = TargetingEngine.linearAim(
                        getX(), getY(), target, sprayPower,
                        getBattleFieldWidth(), getBattleFieldHeight());

                // Sweep across a 5-ray fan (-0.18 .. +0.18 rad)
                double[] offsets = new double[]{-0.18, -0.09, 0.0, 0.09, 0.18};
                double offset = offsets[fanStep % offsets.length];
                fanStep++;

                double aimAngle = baseAim + offset;
                setTurnGunRightRadians(Utils.normalRelativeAngle(aimAngle - getGunHeadingRadians()));

                if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) < 0.12
                        && getEnergy() > sprayPower + 0.5) {
                    setFire(sprayPower);
                }
            }

            if (getTime() % 23 == 0) {
                moveOrientation = -moveOrientation;
            }
            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 140.0, 24.0, 100.0);
            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), Color.YELLOW);
    }
}
