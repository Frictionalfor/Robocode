package army.gene;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;

/**
 * Parameterized Genetic Algorithm Tank: loads 10 evolvable DNA genes from
 * {@code getDataFile("genome.txt")} (bred by {@code scripts/breed_bot.c}) to tune
 * orbit angle, standoff range, anti-gravity blend, wall margin, power curve, and gun mode.
 */
public class SwanandGeneBot extends ArmyBotBase {
    // Default champion baseline genes
    private double orbitDeg = 82.0;
    private double distTarget = 270.0;
    private double antiGravBlend = 0.35;
    private double wallMargin = 24.0;
    private double wallStick = 145.0;
    private double powerClose = 3.0;
    private double powerMid = 2.0;
    private double powerFar = 1.1;
    private long flipTicks = 22L;
    private int gunMode = 2; // 0=Linear, 1=Circular, 2=VirtualGun

    private long nextFlipTime = 0;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(40, 175, 95), new Color(255, 230, 70), Color.GREEN, Color.YELLOW);
    }

    @Override
    public void run() {
        initArmyBot();
        loadGenome();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectClosestHostile();
            double moveAngle;

            double antiGrav = GeoMath.computeAntiGravityAngle(
                    getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                    getAllEnemies(), 4500.0, 22000.0);

            if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                double distAdjust = GeoMath.clamp((target.distance - distTarget) / 280.0, -0.45, 0.45);
                double orbit = bearing + moveOrientation * (Math.toRadians(orbitDeg) - distAdjust);
                moveAngle = Math.atan2(
                        Math.sin(orbit) * (1.0 - antiGravBlend) + Math.sin(antiGrav) * antiGravBlend,
                        Math.cos(orbit) * (1.0 - antiGravBlend) + Math.cos(antiGrav) * antiGravBlend);

                if (getTime() >= nextFlipTime) {
                    if (Math.random() < 0.45) {
                        moveOrientation = -moveOrientation;
                    }
                    nextFlipTime = getTime() + Math.max(8L, flipTicks);
                }

                double power = target.distance < 190.0 ? powerClose
                        : (target.distance < 380.0 ? powerMid : powerFar);
                power = GeoMath.clamp(power, 0.1, Math.min(3.0, Math.max(0.1, getEnergy() - 0.15)));
                boolean useVg = (gunMode >= 2);
                if (gunMode == 0) {
                    double aim = TargetingEngine.linearAim(
                            getX(), getY(), target, power, getBattleFieldWidth(), getBattleFieldHeight());
                    setTurnGunRightRadians(robocode.util.Utils.normalRelativeAngle(aim - getGunHeadingRadians()));
                    if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) <= 0.065
                            && !isFriendlyInLineOfFire(aim, target.distance, power)) {
                        setFire(power);
                    }
                } else {
                    aimAndFire(target, power, 0.065, useVg);
                }
            } else {
                moveAngle = antiGrav;
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, wallStick, wallMargin, 110.0);
            updateRadar(target);
            execute();
        }
    }

    private void loadGenome() {
        try {
            File f = getDataFile("genome.txt");
            if (f == null || !f.exists()) {
                return;
            }
            try (BufferedReader br = new BufferedReader(new FileReader(f))) {
                String line = br.readLine();
                if (line == null) {
                    return;
                }
                String[] p = line.trim().split("\\s+");
                if (p.length >= 10) {
                    orbitDeg = GeoMath.clamp(Double.parseDouble(p[0]), 55.0, 115.0);
                    distTarget = GeoMath.clamp(Double.parseDouble(p[1]), 140.0, 460.0);
                    antiGravBlend = GeoMath.clamp(Double.parseDouble(p[2]), 0.05, 0.85);
                    wallMargin = GeoMath.clamp(Double.parseDouble(p[3]), 18.0, 48.0);
                    wallStick = GeoMath.clamp(Double.parseDouble(p[4]), 100.0, 180.0);
                    powerClose = GeoMath.clamp(Double.parseDouble(p[5]), 1.0, 3.0);
                    powerMid = GeoMath.clamp(Double.parseDouble(p[6]), 0.6, 2.8);
                    powerFar = GeoMath.clamp(Double.parseDouble(p[7]), 0.2, 2.0);
                    flipTicks = (long) GeoMath.clamp(Double.parseDouble(p[8]), 8.0, 45.0);
                    gunMode = (int) GeoMath.clamp(Math.round(Double.parseDouble(p[9])), 0, 2);
                }
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        g.setColor(Color.GREEN);
        g.drawString(String.format("DNA: orb=%.0f dst=%.0f ag=%.2f", orbitDeg, distTarget, antiGravBlend),
                (int) getX() - 65, (int) getY() + 34);
        drawTargetLine(g, selectClosestHostile(), Color.GREEN);
    }
}
