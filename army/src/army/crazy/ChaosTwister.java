package army.crazy;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;

/**
 * Chaotic erratic jitter-tank that randomizes speed and turn bursts to break pattern matchers
 * while alternating rapid snap-shots and surprise heavy slugs.
 */
public class ChaosTwister extends ArmyBotBase {
    private final Random rng = new Random();
    private long nextChaosTick = 0;
    private double chaosTurnDelta = 0.4;

    @Override
    protected void configureColors() {
        setBodyColor(new Color(255, 80, 200));
        setGunColor(Color.CYAN);
        setRadarColor(Color.GREEN);
        setBulletColor(Color.PINK);
        setScanColor(Color.YELLOW);
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            if (getTime() >= nextChaosTick) {
                setMaxVelocity(2.5 + rng.nextDouble() * 5.5);
                if (rng.nextDouble() < 0.45) {
                    moveOrientation = -moveOrientation;
                }
                chaosTurnDelta = (rng.nextDouble() - 0.5) * 2.2;
                nextChaosTick = getTime() + 6 + rng.nextInt(10);
            }

            EnemySnapshot target = selectClosestHostile();
            double baseAngle = target != null
                    ? GeoMath.angleBetween(getX(), getY(), target.x, target.y)
                            + moveOrientation * (Math.PI / 2.0) + chaosTurnDelta
                    : getHeadingRadians() + chaosTurnDelta;

            GeoMath.moveSmoothToward(this, baseAngle, moveOrientation, 135.0, 25.0, 100.0);

            if (target != null) {
                boolean heavySnap = rng.nextDouble() < 0.25 && getEnergy() > 25.0;
                double power = heavySnap ? 2.8 : (0.5 + rng.nextDouble() * 1.1);
                power = Math.min(power, Math.max(0.1, getEnergy() - 0.2));

                double aim = (rng.nextDouble() < 0.5)
                        ? TargetingEngine.circularAim(
                                getX(), getY(), target, power, getBattleFieldWidth(), getBattleFieldHeight())
                        : TargetingEngine.linearAim(
                                getX(), getY(), target, power, getBattleFieldWidth(), getBattleFieldHeight());
                double jitter = (rng.nextDouble() - 0.5) * 0.08;
                setTurnGunRightRadians(Utils.normalRelativeAngle(aim + jitter - getGunHeadingRadians()));

                if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) < 0.14
                        && getEnergy() > power + 0.1) {
                    setFire(power);
                }
            }

            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectClosestHostile(), Color.PINK);
    }
}
