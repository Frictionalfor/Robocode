package army.legends;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import robocode.HitByBulletEvent;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;

/**
 * NovaChaos: alternates rapid chaotic speed bursts with 3-ray plasma fan volleys
 * to saturate tight melee brawls.
 */
public class NovaChaos extends ArmyBotBase {
    private final Random rng = new Random();
    private long nextShift = 0;
    private int rayIdx = 0;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(255, 40, 120), Color.YELLOW, Color.WHITE, Color.MAGENTA);
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            if (getTime() >= nextShift) {
                setMaxVelocity(4.0 + rng.nextDouble() * 4.0);
                if (rng.nextDouble() < 0.45) {
                    moveOrientation = -moveOrientation;
                }
                nextShift = getTime() + 9L + rng.nextInt(10);
            }

            EnemySnapshot target = selectClosestHostile();
            double moveAngle = GeoMath.computeAntiGravityAngle(
                    getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                    getAllEnemies(), 4000.0, 18000.0);
            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 140.0, 24.0, 105.0);

            if (target != null) {
                double power = getEnergy() > 20.0 ? 1.2 : 0.4;
                double[] fan = new double[]{-0.08, 0.0, 0.08};
                double aim = GeoMath.angleBetween(getX(), getY(), target.x, target.y) + fan[rayIdx % 3];
                rayIdx++;
                setTurnGunRightRadians(Utils.normalRelativeAngle(aim - getGunHeadingRadians()));
                if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) <= 0.10
                        && getEnergy() > power + 0.2) {
                    setFire(power);
                }
            }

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
        drawTargetLine(g, selectClosestHostile(), Color.MAGENTA);
    }
}
