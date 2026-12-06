package ag.robo;

import robocode.AdvancedRobot;
import robocode.Bullet;
import robocode.Rules;
import robocode.util.Utils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Two-wave True Wave Surfing with hitbox-width GF integration, blended slow/fast danger profiles,
 * Round-1 Head-On/Linear priors, midair bullet-hit learning, and wall-smoothed orbital fallback.
 */
public final class WaveSurfer {

    private static final int GF_BINS = 47;
    private static final int CENTER_BIN = (GF_BINS - 1) / 2;
    private static final int MAX_TRACKED_ENEMIES = 16;

    private static final class SurfStats {
        final double[] slowBins = new double[GF_BINS];
        final double[] fastBins = new double[GF_BINS];

        SurfStats() {
            addHitToBins(slowBins, CENTER_BIN, 0.45);
            addHitToBins(slowBins, gfToBin(0.45), 0.20);
            addHitToBins(fastBins, CENTER_BIN, 0.45);
            addHitToBins(fastBins, gfToBin(0.45), 0.20);
        }

        double dangerAt(int bin) {
            return 0.55 * slowBins[bin] + 0.45 * fastBins[bin];
        }
    }

    private static final Map<String, SurfStats> ENEMY_SURF_STATS = new HashMap<>();

    private static final class EnemyWave {
        final double fireX;
        final double fireY;
        final long fireTime;
        final double bulletPower;
        final double bulletSpeed;
        final double directAngle;
        final int direction;

        EnemyWave(EnemyTracker.EnemyFireEvent ev) {
            this.fireX = ev.fireX;
            this.fireY = ev.fireY;
            this.fireTime = ev.fireTime;
            this.bulletPower = ev.bulletPower;
            this.bulletSpeed = ev.bulletSpeed;
            this.directAngle = ev.directAngle;
            this.direction = ev.surfDirection;
        }

        double distanceTraveled(long time) {
            return (time - fireTime) * bulletSpeed;
        }
    }

    private final List<EnemyWave> waves = new ArrayList<>();
    private int orbitDirection = 1;
    private long lastFlipTime = -100;

    public void resetRound() {
        waves.clear();
    }

    public void addWave(EnemyTracker.EnemyFireEvent ev) {
        if (ev != null) {
            waves.add(new EnemyWave(ev));
        }
    }

    private SurfStats getStatsFor(String enemyName) {
        String key = (enemyName == null) ? "_default" : enemyName;
        SurfStats stats = ENEMY_SURF_STATS.get(key);
        if (stats == null) {
            if (ENEMY_SURF_STATS.size() >= MAX_TRACKED_ENEMIES) {
                ENEMY_SURF_STATS.clear();
            }
            stats = new SurfStats();
            ENEMY_SURF_STATS.put(key, stats);
        }
        return stats;
    }

    public void recordBulletHit(String enemyName, long time, Bullet bullet) {
        if (bullet == null) return;
        EnemyWave match = findMatchingWave(time, bullet.getX(), bullet.getY(), bullet.getVelocity());
        if (match == null) return;

        double hitAngle = GeoUtils.absBearing(match.fireX, match.fireY, bullet.getX(), bullet.getY());
        double offset = Utils.normalRelativeAngle(hitAngle - match.directAngle);
        double maxEsc = GeoUtils.maxEscapeAngle(match.bulletSpeed);
        double gf = GeoUtils.clamp(offset / (match.direction * maxEsc), -1.0, 1.0);
        int hitBin = gfToBin(gf);

        SurfStats stats = getStatsFor(enemyName);
        decayBins(stats.slowBins, 0.93);
        decayBins(stats.fastBins, 0.78);

        double weight = 0.65 + 0.35 * match.bulletPower;
        addHitToBins(stats.slowBins, hitBin, weight);
        addHitToBins(stats.fastBins, hitBin, weight);
        waves.remove(match);
    }

    private EnemyWave findMatchingWave(long time, double bx, double by, double bVel) {
        EnemyWave best = null;
        double bestErr = 55.0;
        for (EnemyWave w : waves) {
            double distDiff = Math.abs(GeoUtils.distance(w.fireX, w.fireY, bx, by) - w.distanceTraveled(time));
            double velDiff = Math.abs(w.bulletSpeed - bVel);
            if (velDiff < 0.6 && distDiff < bestErr) {
                bestErr = distDiff;
                best = w;
            }
        }
        return best;
    }

    private static void decayBins(double[] bins, double factor) {
        for (int i = 0; i < GF_BINS; i++) {
            bins[i] *= factor;
        }
    }

    private static void addHitToBins(double[] bins, int hitBin, double weight) {
        for (int i = 0; i < GF_BINS; i++) {
            double d = i - hitBin;
            bins[i] += weight / (d * d * 0.25 + 1.0);
        }
    }

    private static int gfToBin(double gf) {
        int bin = (int) Math.round((gf + 1.0) * 0.5 * (GF_BINS - 1));
        return Math.max(0, Math.min(GF_BINS - 1, bin));
    }

    public void update(AdvancedRobot bot, EnemyTracker enemy) {
        long time = bot.getTime();
        double myX = bot.getX();
        double myY = bot.getY();

        Iterator<EnemyWave> it = waves.iterator();
        while (it.hasNext()) {
            EnemyWave w = it.next();
            if (w.distanceTraveled(time) > GeoUtils.distance(w.fireX, w.fireY, myX, myY) + 45.0) {
                it.remove();
            }
        }

        if (!enemy.hasTarget()) {
            double toCenter = GeoUtils.absBearing(myX, myY, GeoUtils.FIELD_WIDTH * 0.5, GeoUtils.FIELD_HEIGHT * 0.5);
            double smoothed = GeoUtils.wallSmooth(myX, myY, toCenter, 1, 110.0, GeoUtils.WALL_MARGIN);
            moveAtAngle(bot, smoothed, Rules.MAX_VELOCITY);
            return;
        }

        EnemyWave[] closestPair = findTwoClosestWaves(time, myX, myY);
        EnemyWave primary = closestPair[0];
        if (primary == null) {
            doFallbackOrbit(bot, enemy);
            return;
        }
        EnemyWave secondary = closestPair[1];

        SurfStats stats = getStatsFor(enemy.getName());
        double dangerLeft = evaluateSurfOption(bot, enemy, primary, secondary, stats, -1);
        double dangerStop = evaluateSurfOption(bot, enemy, primary, secondary, stats, 0);
        double dangerRight = evaluateSurfOption(bot, enemy, primary, secondary, stats, 1);

        int chosenDir = 1;
        double bestDanger = dangerRight;
        if (dangerLeft < bestDanger) {
            bestDanger = dangerLeft;
            chosenDir = -1;
        }
        if (dangerStop < bestDanger * 0.90) {
            chosenDir = 0;
        }

        if (chosenDir == 0) {
            double desiredAngle = computeOrbitAngle(myX, myY, primary.fireX, primary.fireY, 1, enemy);
            double smoothed = GeoUtils.wallSmooth(myX, myY, desiredAngle, 1, 120.0, GeoUtils.WALL_MARGIN);
            moveAtAngle(bot, smoothed, 0.0);
        } else {
            double desiredAngle = computeOrbitAngle(myX, myY, primary.fireX, primary.fireY, chosenDir, enemy);
            double smoothed = GeoUtils.wallSmooth(myX, myY, desiredAngle, chosenDir, 120.0, GeoUtils.WALL_MARGIN);
            moveAtAngle(bot, smoothed, Rules.MAX_VELOCITY);
        }
    }

    private EnemyWave[] findTwoClosestWaves(long time, double myX, double myY) {
        EnemyWave first = null;
        EnemyWave second = null;
        double t1 = Double.POSITIVE_INFINITY;
        double t2 = Double.POSITIVE_INFINITY;

        for (EnemyWave w : waves) {
            double distToUs = GeoUtils.distance(w.fireX, w.fireY, myX, myY) - w.distanceTraveled(time);
            double tti = distToUs / Math.max(1.0, w.bulletSpeed);
            if (tti > -0.8) {
                if (tti < t1) {
                    t2 = t1;
                    second = first;
                    t1 = tti;
                    first = w;
                } else if (tti < t2) {
                    t2 = tti;
                    second = w;
                }
            }
        }
        return new EnemyWave[]{first, second};
    }

    private double evaluateSurfOption(AdvancedRobot bot, EnemyTracker enemy,
                                      EnemyWave primary, EnemyWave secondary,
                                      SurfStats stats, int dir) {
        double[] state = {
                bot.getX(),
                bot.getY(),
                bot.getHeadingRadians(),
                bot.getVelocity()
        };

        long simTime = simulateWavePass(state, bot.getTime(), primary, enemy, dir);
        double danger = scoreWaveDanger(primary, state[0], state[1], stats);

        if (secondary != null) {
            double minBestSecondary = Double.POSITIVE_INFINITY;
            for (int nextDir : new int[]{-1, 0, 1}) {
                double[] s2 = state.clone();
                simulateWavePass(s2, simTime, secondary, enemy, nextDir);
                double d2 = scoreWaveDanger(secondary, s2[0], s2[1], stats);
                if (d2 < minBestSecondary) {
                    minBestSecondary = d2;
                }
            }
            danger += 0.35 * minBestSecondary;
        }

        double distToEnemy = GeoUtils.distance(state[0], state[1], enemy.getX(), enemy.getY());
        double minSafeDist = enemy.isLikelyRammer() ? 245.0 : 170.0;
        if (distToEnemy < minSafeDist) {
            danger += (minSafeDist - distToEnemy) * 0.035;
        }
        double minWall = GeoUtils.minWallDistance(state[0], state[1]);
        if (minWall < 36.0) {
            danger += (36.0 - minWall) * 0.045;
        }
        return danger;
    }

    private long simulateWavePass(double[] state, long startTime, EnemyWave wave, EnemyTracker enemy, int dir) {
        long simTime = startTime;
        double maxSpeed = (dir == 0) ? 0.0 : Rules.MAX_VELOCITY;
        int smoothDir = (dir == 0) ? 1 : dir;

        for (int step = 0; step < 85; step++) {
            simTime++;
            double orbitAngle = computeOrbitAngle(state[0], state[1], wave.fireX, wave.fireY, smoothDir, enemy);
            double smoothed = GeoUtils.wallSmooth(state[0], state[1], orbitAngle, smoothDir, 120.0, GeoUtils.WALL_MARGIN);
            GeoUtils.stepRobotPhysics(state, smoothed, maxSpeed);

            double waveDist = wave.distanceTraveled(simTime);
            double robotDist = GeoUtils.distance(wave.fireX, wave.fireY, state[0], state[1]);
            if (waveDist >= robotDist - 10.0) {
                break;
            }
        }
        return simTime;
    }

    /**
     * Integrates danger across the robot's angular hitbox width [gfCenter - gfHalf, gfCenter + gfHalf].
     */
    private static double scoreWaveDanger(EnemyWave wave, double x, double y, SurfStats stats) {
        double dist = GeoUtils.distance(wave.fireX, wave.fireY, x, y);
        double hitAngle = GeoUtils.absBearing(wave.fireX, wave.fireY, x, y);
        double offset = Utils.normalRelativeAngle(hitAngle - wave.directAngle);
        double maxEsc = GeoUtils.maxEscapeAngle(wave.bulletSpeed);
        double gfCenter = offset / (wave.direction * maxEsc);
        double gfHalf = Math.atan2(GeoUtils.ROBOT_HALF_SIZE, Math.max(36.0, dist)) / maxEsc;

        int bLow = gfToBin(GeoUtils.clamp(gfCenter - gfHalf, -1.0, 1.0));
        int bHigh = gfToBin(GeoUtils.clamp(gfCenter + gfHalf, -1.0, 1.0));
        int lo = Math.min(bLow, bHigh);
        int hi = Math.max(bLow, bHigh);

        double sum = 0.0;
        for (int b = lo; b <= hi; b++) {
            sum += stats.dangerAt(b);
        }
        double avgDanger = sum / Math.max(1, hi - lo + 1);
        double centerDanger = stats.dangerAt(gfToBin(GeoUtils.clamp(gfCenter, -1.0, 1.0)));
        double powerWeight = 0.55 + 0.45 * wave.bulletPower;
        return (0.6 * avgDanger + 0.4 * centerDanger) * powerWeight;
    }

    private double computeOrbitAngle(double myX, double myY, double refX, double refY,
                                     int dir, EnemyTracker enemy) {
        double angleFromRef = GeoUtils.absBearing(refX, refY, myX, myY);
        double dist = GeoUtils.distance(refX, refY, myX, myY);
        double preferredDist = enemy.isLikelyRammer() ? 430.0 : 375.0;
        double rangeAdjust = GeoUtils.clamp((dist - preferredDist) / 420.0, -0.35, 0.35);
        return angleFromRef + dir * (Math.PI * 0.5 + rangeAdjust);
    }

    private void doFallbackOrbit(AdvancedRobot bot, EnemyTracker enemy) {
        double myX = bot.getX();
        double myY = bot.getY();
        long time = bot.getTime();

        if (time - lastFlipTime > 28 && Math.random() < 0.08) {
            orbitDirection = -orbitDirection;
            lastFlipTime = time;
        }
        if (GeoUtils.minWallDistance(myX, myY) < 42.0 && time - lastFlipTime > 12) {
            orbitDirection = -orbitDirection;
            lastFlipTime = time;
        }

        double orbitAngle = computeOrbitAngle(myX, myY, enemy.getX(), enemy.getY(), orbitDirection, enemy);
        double smoothed = GeoUtils.wallSmooth(myX, myY, orbitAngle, orbitDirection, 120.0, GeoUtils.WALL_MARGIN);
        moveAtAngle(bot, smoothed, Rules.MAX_VELOCITY);
    }

    public static void moveAtAngle(AdvancedRobot bot, double targetAngle, double maxSpeed) {
        double diff = Utils.normalRelativeAngle(targetAngle - bot.getHeadingRadians());
        double direction = 1.0;
        if (Math.abs(diff) > Math.PI * 0.5) {
            diff = Utils.normalRelativeAngle(diff + Math.PI);
            direction = -1.0;
        }
        bot.setTurnRightRadians(diff);
        bot.setMaxVelocity(maxSpeed);
        bot.setAhead(120.0 * direction);
    }
}
