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
 * 7-Gun Virtual Gun Array (Segmented GF, Fast GF, Anti-Surfer GF, Symbolic Pattern Matcher,
 * Circular, Linear, Head-On) with real-fire gun selection and adaptive energy management.
 */
public final class VirtualGunSystem {

    public static final int NUM_GUNS = 7;
    private static final int GUN_GF_SEG = 0;
    private static final int GUN_GF_FAST = 1;
    private static final int GUN_ANTI_SURF = 2;
    private static final int GUN_PATTERN = 3;
    private static final int GUN_CIRCULAR = 4;
    private static final int GUN_LINEAR = 5;
    private static final int GUN_HEAD_ON = 6;

    private static final int GF_BINS = 31;
    private static final int CENTER_BIN = (GF_BINS - 1) / 2;
    private static final int MAX_TRACKED_ENEMIES = 16;

    // 4 dist * 4 latVel * 3 wallDist * 3 accel = 144 segments
    private static final int SEG_DIST = 4;
    private static final int SEG_LAT = 4;
    private static final int SEG_WALL = 3;
    private static final int SEG_ACCEL = 3;
    private static final int TOTAL_SEGMENTS = SEG_DIST * SEG_LAT * SEG_WALL * SEG_ACCEL;
    private static final int FAST_SEGMENTS = 9;

    // Pattern matcher history ring buffer
    private static final int PATTERN_CAP = 600;
    private static final int PATTERN_WINDOW = 5;

    private static final class EnemyGunProfile {
        final double[][] segBins = new double[TOTAL_SEGMENTS][GF_BINS];
        final double[][] fastBins = new double[FAST_SEGMENTS][GF_BINS];
        final double[][] antiSurfBins = new double[FAST_SEGMENTS][GF_BINS];
        final double[] gunHits = new double[NUM_GUNS];
        final double[] gunShots = new double[NUM_GUNS];
        int realShotsCount = 0;

        // Pattern history
        final double[] velHist = new double[PATTERN_CAP];
        final double[] dHeadHist = new double[PATTERN_CAP];
        final double[] wallHist = new double[PATTERN_CAP];
        int histCount = 0;
        long lastHistTime = -100;
        double lastEnemyHeading = 0.0;

        EnemyGunProfile() {
            gunHits[GUN_CIRCULAR] = 0.25;
            gunShots[GUN_CIRCULAR] = 1.0;
            gunHits[GUN_LINEAR] = 0.22;
            gunShots[GUN_LINEAR] = 1.0;
            gunHits[GUN_PATTERN] = 0.20;
            gunShots[GUN_PATTERN] = 1.0;
            gunHits[GUN_GF_FAST] = 0.18;
            gunShots[GUN_GF_FAST] = 1.0;
            gunHits[GUN_GF_SEG] = 0.16;
            gunShots[GUN_GF_SEG] = 1.0;
            gunHits[GUN_ANTI_SURF] = 0.15;
            gunShots[GUN_ANTI_SURF] = 1.0;
            gunHits[GUN_HEAD_ON] = 0.10;
            gunShots[GUN_HEAD_ON] = 1.0;
        }

        void recordPatternTick(long time, EnemyTracker enemy) {
            if (time == lastHistTime) return;
            double dHead = (histCount > 0 && (time - lastHistTime) <= 2)
                    ? Utils.normalRelativeAngle(enemy.getHeading() - lastEnemyHeading)
                    : enemy.getTurnRate();
            dHead = GeoUtils.clamp(dHead, -Rules.MAX_TURN_RATE_RADIANS, Rules.MAX_TURN_RATE_RADIANS);

            int idx = histCount % PATTERN_CAP;
            velHist[idx] = enemy.getVelocity();
            dHeadHist[idx] = dHead;
            wallHist[idx] = (GeoUtils.minWallDistance(enemy.getX(), enemy.getY()) < 36.0) ? 1.0 : 0.0;
            histCount++;
            lastHistTime = time;
            lastEnemyHeading = enemy.getHeading();
        }
    }

    private static final Map<String, EnemyGunProfile> PROFILES = new HashMap<>();

    private static final class VirtualWave {
        final String enemyName;
        final double fireX;
        final double fireY;
        final long fireTime;
        final double bulletSpeed;
        final double directAngle;
        final int direction;
        final int segIdx;
        final int fastIdx;
        final boolean realFire;
        final double[] gunAngles;

        VirtualWave(String enemyName, double fireX, double fireY, long fireTime,
                    double bulletSpeed, double directAngle, int direction,
                    int segIdx, int fastIdx, boolean realFire, double[] gunAngles) {
            this.enemyName = enemyName;
            this.fireX = fireX;
            this.fireY = fireY;
            this.fireTime = fireTime;
            this.bulletSpeed = bulletSpeed;
            this.directAngle = directAngle;
            this.direction = direction;
            this.segIdx = segIdx;
            this.fastIdx = fastIdx;
            this.realFire = realFire;
            this.gunAngles = gunAngles;
        }

        double distanceTraveled(long time) {
            return (time - fireTime) * bulletSpeed;
        }
    }

    private final List<VirtualWave> activeWaves = new ArrayList<>();
    private long lastVirtualSampleTime = -100;

    public void resetRound() {
        activeWaves.clear();
        lastVirtualSampleTime = -100;
    }

    private EnemyGunProfile getProfile(String enemyName) {
        String key = (enemyName == null) ? "_default" : enemyName;
        EnemyGunProfile p = PROFILES.get(key);
        if (p == null) {
            if (PROFILES.size() >= MAX_TRACKED_ENEMIES) {
                PROFILES.clear();
            }
            p = new EnemyGunProfile();
            PROFILES.put(key, p);
        }
        return p;
    }

    public void updateAndFire(AdvancedRobot bot, EnemyTracker enemy) {
        long time = bot.getTime();
        double myX = bot.getX();
        double myY = bot.getY();

        if (enemy.hasTarget()) {
            updateWaves(time, enemy);
        }

        if (!enemy.hasTarget() || bot.getOthers() == 0 || (time - enemy.getLastScanTime()) > 4) {
            return;
        }

        EnemyGunProfile profile = getProfile(enemy.getName());
        profile.recordPatternTick(time, enemy);

        int bestGun = selectBestGun(profile);
        double bestHitRate = getHitRate(profile, bestGun);

        double power = chooseBulletPower(bot, enemy, bestHitRate);
        double evalPower = (power > 0.0) ? power : 1.9;
        double bulletSpeed = Rules.getBulletSpeed(evalPower);

        double directAngle = GeoUtils.absBearing(myX, myY, enemy.getX(), enemy.getY());
        double lateralVel = enemy.getVelocity() * Math.sin(enemy.getHeading() - directAngle);
        int direction = (lateralVel >= 0) ? 1 : -1;

        int segIdx = computeSegmentedIndex(enemy, lateralVel);
        int fastIdx = computeFastIndex(enemy, lateralVel);

        double[] gunAngles = new double[NUM_GUNS];
        gunAngles[GUN_GF_SEG] = aimGuessFactor(profile.segBins[segIdx], profile.fastBins[fastIdx],
                directAngle, direction, bulletSpeed);
        gunAngles[GUN_GF_FAST] = aimGuessFactor(profile.fastBins[fastIdx], null,
                directAngle, direction, bulletSpeed);
        gunAngles[GUN_ANTI_SURF] = aimGuessFactor(profile.antiSurfBins[fastIdx], profile.fastBins[fastIdx],
                directAngle, direction, bulletSpeed);
        gunAngles[GUN_CIRCULAR] = aimIterative(myX, myY, enemy, bulletSpeed, true);
        gunAngles[GUN_PATTERN] = aimPattern(myX, myY, enemy, profile, bulletSpeed, gunAngles[GUN_CIRCULAR]);
        gunAngles[GUN_LINEAR] = aimIterative(myX, myY, enemy, bulletSpeed, false);
        gunAngles[GUN_HEAD_ON] = directAngle;

        double chosenAngle = gunAngles[bestGun];
        double gunTurn = Utils.normalRelativeAngle(chosenAngle - bot.getGunHeadingRadians());
        bot.setTurnGunRightRadians(gunTurn);

        boolean firedReal = false;
        double fireTolerance = Math.max(Math.toRadians(10.5),
                Math.atan2(GeoUtils.ROBOT_HALF_SIZE, Math.max(40.0, enemy.getDistance())));

        if (power > 0.0 && bot.getGunHeat() <= 0.0 && Math.abs(gunTurn) <= fireTolerance) {
            Bullet b = bot.setFireBullet(power);
            if (b != null) {
                firedReal = true;
                activeWaves.add(new VirtualWave(
                        enemy.getName(), myX, myY, time, bulletSpeed,
                        directAngle, direction, segIdx, fastIdx, true, gunAngles));
            }
        }

        if (!firedReal && profile.realShotsCount < 8 && (time - lastVirtualSampleTime) >= 6) {
            lastVirtualSampleTime = time;
            activeWaves.add(new VirtualWave(
                    enemy.getName(), myX, myY, time, bulletSpeed,
                    directAngle, direction, segIdx, fastIdx, false, gunAngles));
        }
    }

    private void updateWaves(long time, EnemyTracker enemy) {
        double ex = enemy.getX();
        double ey = enemy.getY();
        double distTolerance = Math.atan2(GeoUtils.ROBOT_HALF_SIZE, Math.max(36.0, enemy.getDistance()));

        Iterator<VirtualWave> it = activeWaves.iterator();
        while (it.hasNext()) {
            VirtualWave w = it.next();
            double distToEnemy = GeoUtils.distance(w.fireX, w.fireY, ex, ey);
            if (w.distanceTraveled(time) >= distToEnemy - 6.0) {
                EnemyGunProfile profile = getProfile(w.enemyName);
                double actualAngle = GeoUtils.absBearing(w.fireX, w.fireY, ex, ey);
                double offset = Utils.normalRelativeAngle(actualAngle - w.directAngle);
                double maxEsc = GeoUtils.maxEscapeAngle(w.bulletSpeed);
                double gf = GeoUtils.clamp(offset / (w.direction * maxEsc), -1.0, 1.0);
                int hitBin = gfToBin(gf);

                double binWeight = w.realFire ? 1.0 : 0.28;
                recordBinHit(profile.segBins[w.segIdx], hitBin, binWeight, 0.96);
                recordBinHit(profile.fastBins[w.fastIdx], hitBin, binWeight, 0.96);
                if (w.realFire) {
                    profile.realShotsCount++;
                    recordBinHit(profile.antiSurfBins[w.fastIdx], hitBin, 1.0, 0.87);
                }

                if (w.realFire || profile.realShotsCount < 6) {
                    double scoreWeight = w.realFire ? 1.0 : 0.25;
                    for (int g = 0; g < NUM_GUNS; g++) {
                        if (!w.realFire && g == GUN_ANTI_SURF) continue;
                        double err = Math.abs(Utils.normalRelativeAngle(w.gunAngles[g] - actualAngle));
                        boolean hit = err <= distTolerance;
                        profile.gunShots[g] = profile.gunShots[g] * 0.965 + scoreWeight;
                        profile.gunHits[g] = profile.gunHits[g] * 0.965 + (hit ? scoreWeight : 0.0);
                    }
                }
                it.remove();
            }
        }
    }

    private static void recordBinHit(double[] bins, int hitBin, double weight, double decay) {
        double total = 0;
        for (int i = 0; i < GF_BINS; i++) {
            bins[i] *= decay;
            double d = i - hitBin;
            bins[i] += weight / (d * d * 0.45 + 1.0);
            total += bins[i];
        }
        if (total > 200.0) {
            double scale = 100.0 / total;
            for (int i = 0; i < GF_BINS; i++) {
                bins[i] *= scale;
            }
        }
    }

    private static double aimGuessFactor(double[] primaryBins, double[] fallbackBins,
                                         double directAngle, int direction, double bulletSpeed) {
        double maxPrimary = 0;
        int bestBin = CENTER_BIN;
        for (int i = 0; i < GF_BINS; i++) {
            if (primaryBins[i] > maxPrimary) {
                maxPrimary = primaryBins[i];
                bestBin = i;
            }
        }
        if (maxPrimary < 0.45 && fallbackBins != null) {
            double maxFallback = 0;
            for (int i = 0; i < GF_BINS; i++) {
                if (fallbackBins[i] > maxFallback) {
                    maxFallback = fallbackBins[i];
                    bestBin = i;
                }
            }
        }
        double gf = (bestBin - CENTER_BIN) / (double) CENTER_BIN;
        return directAngle + direction * gf * GeoUtils.maxEscapeAngle(bulletSpeed);
    }

    private static double aimPattern(double myX, double myY, EnemyTracker enemy,
                                     EnemyGunProfile profile, double bulletSpeed, double fallbackAngle) {
        int count = profile.histCount;
        if (count < 35) {
            return fallbackAngle;
        }
        int usable = Math.min(count, PATTERN_CAP);
        int oldestLogical = count - usable;
        int endLogical = count - 1;

        int bestMatchEnd = -1;
        double bestCost = Double.POSITIVE_INFINITY;
        int minSearch = Math.max(oldestLogical + PATTERN_WINDOW, count - 480);
        int maxSearch = endLogical - 15;

        for (int cand = maxSearch; cand >= minSearch; cand--) {
            double cost = 0.0;
            for (int k = 0; k < PATTERN_WINDOW; k++) {
                int a = (endLogical - k) % PATTERN_CAP;
                int b = (cand - k) % PATTERN_CAP;
                double dv = profile.velHist[a] - profile.velHist[b];
                double dh = profile.dHeadHist[a] - profile.dHeadHist[b];
                double dw = profile.wallHist[a] - profile.wallHist[b];
                cost += dv * dv * 0.15 + dh * dh * 35.0 + dw * dw * 4.0;
                if (cost >= bestCost) break;
            }
            if (cost < bestCost) {
                bestCost = cost;
                bestMatchEnd = cand;
            }
        }

        if (bestMatchEnd < 0) {
            return fallbackAngle;
        }

        double ex = enemy.getX();
        double ey = enemy.getY();
        double eh = enemy.getHeading();
        for (int t = 1; t <= 80; t++) {
            int playLogical = bestMatchEnd + t;
            if (playLogical >= count) {
                playLogical = bestMatchEnd + ((t - 1) % Math.max(1, count - 1 - bestMatchEnd)) + 1;
            }
            int idx = playLogical % PATTERN_CAP;
            eh = Utils.normalAbsoluteAngle(eh + profile.dHeadHist[idx]);
            double nextX = ex + Math.sin(eh) * profile.velHist[idx];
            double nextY = ey + Math.cos(eh) * profile.velHist[idx];
            ex = GeoUtils.clampX(nextX, GeoUtils.ROBOT_HALF_SIZE);
            ey = GeoUtils.clampY(nextY, GeoUtils.ROBOT_HALF_SIZE);
            if (t * bulletSpeed >= GeoUtils.distance(myX, myY, ex, ey)) {
                break;
            }
        }
        return GeoUtils.absBearing(myX, myY, ex, ey);
    }

    private static double aimIterative(double myX, double myY, EnemyTracker enemy,
                                       double bulletSpeed, boolean circular) {
        double ex = enemy.getX();
        double ey = enemy.getY();
        double eh = enemy.getHeading();
        double ev = enemy.getVelocity();
        double turnRate = circular
                ? GeoUtils.clamp(enemy.getTurnRate(), -Rules.MAX_TURN_RATE_RADIANS, Rules.MAX_TURN_RATE_RADIANS)
                : 0.0;

        for (int t = 1; t <= 85; t++) {
            eh = Utils.normalAbsoluteAngle(eh + turnRate);
            double nextX = ex + Math.sin(eh) * ev;
            double nextY = ey + Math.cos(eh) * ev;
            if (!GeoUtils.inField(nextX, nextY, GeoUtils.ROBOT_HALF_SIZE)) {
                ex = GeoUtils.clampX(nextX, GeoUtils.ROBOT_HALF_SIZE);
                ey = GeoUtils.clampY(nextY, GeoUtils.ROBOT_HALF_SIZE);
                ev = 0.0;
            } else {
                ex = nextX;
                ey = nextY;
            }
            if (t * bulletSpeed >= GeoUtils.distance(myX, myY, ex, ey)) {
                break;
            }
        }
        return GeoUtils.absBearing(myX, myY, ex, ey);
    }

    private int selectBestGun(EnemyGunProfile profile) {
        int best = GUN_CIRCULAR;
        double bestRate = -1.0;
        for (int g = 0; g < NUM_GUNS; g++) {
            double rate = getHitRate(profile, g);
            if (rate > bestRate) {
                bestRate = rate;
                best = g;
            }
        }
        return best;
    }

    private static double getHitRate(EnemyGunProfile profile, int gun) {
        return profile.gunHits[gun] / Math.max(1.0, profile.gunShots[gun]);
    }

    private double chooseBulletPower(AdvancedRobot bot, EnemyTracker enemy, double hitRate) {
        double myE = bot.getEnergy();
        double enE = enemy.getEnergy();
        double dist = enemy.getDistance();

        if (enE <= 0.01) {
            return (myE > 0.2) ? 0.1 : 0.0;
        }
        if (myE <= 0.25) {
            return 0.0;
        }

        double power;
        if (dist < 140.0) {
            power = 3.0;
        } else if (dist < 310.0) {
            power = (hitRate > 0.34) ? 2.6 : 2.0;
        } else if (dist < 490.0) {
            power = (hitRate > 0.28) ? 2.1 : 1.5;
        } else {
            power = (hitRate > 0.24) ? 1.6 : 1.1;
        }

        if (myE > enE + 25.0 && myE > 40.0 && dist < 420.0) {
            power = Math.min(Rules.MAX_BULLET_POWER, power + 0.35);
        } else if (myE < enE - 20.0 && myE < 35.0) {
            power = Math.min(power, 1.4);
        }

        if (myE < 22.0) {
            power = Math.min(power, Math.max(0.4, myE * 0.085));
        }

        double lethalPower = (enE <= 4.0) ? (enE / 4.0 + 0.02) : ((enE + 2.0) / 6.0 + 0.02);
        power = Math.min(power, lethalPower);
        power = GeoUtils.clamp(power, Rules.MIN_BULLET_POWER, Rules.MAX_BULLET_POWER);

        if (power >= myE - 0.05 && enE > Rules.getBulletDamage(power)) {
            return 0.0;
        }
        return power;
    }

    private static int computeSegmentedIndex(EnemyTracker enemy, double lateralVel) {
        double dist = enemy.getDistance();
        int dBin = (dist < 160) ? 0 : (dist < 320) ? 1 : (dist < 500) ? 2 : 3;

        double absLat = Math.abs(lateralVel);
        int lBin = (absLat < 1.5) ? 0 : (absLat < 4.0) ? 1 : (absLat < 6.5) ? 2 : 3;

        double moveHeading = (enemy.getVelocity() >= 0)
                ? enemy.getHeading()
                : Utils.normalAbsoluteAngle(enemy.getHeading() + Math.PI);
        double probeX = enemy.getX() + Math.sin(moveHeading) * 110.0;
        double probeY = enemy.getY() + Math.cos(moveHeading) * 110.0;
        int wBin = GeoUtils.inField(probeX, probeY, 20.0)
                ? (GeoUtils.inField(enemy.getX() + Math.sin(moveHeading) * 180.0,
                        enemy.getY() + Math.cos(moveHeading) * 180.0, 20.0) ? 2 : 1)
                : 0;

        double dv = Math.abs(enemy.getVelocity()) - Math.abs(enemy.getPrevVelocity());
        int aBin = (dv < -0.5) ? 0 : (dv > 0.5) ? 2 : 1;

        return ((dBin * SEG_LAT + lBin) * SEG_WALL + wBin) * SEG_ACCEL + aBin;
    }

    private static int computeFastIndex(EnemyTracker enemy, double lateralVel) {
        double dist = enemy.getDistance();
        int dBin = (dist < 220) ? 0 : (dist < 440) ? 1 : 2;
        double absLat = Math.abs(lateralVel);
        int lBin = (absLat < 2.2) ? 0 : (absLat < 5.5) ? 1 : 2;
        return dBin * 3 + lBin;
    }

    private static int gfToBin(double gf) {
        int bin = (int) Math.round((gf + 1.0) * 0.5 * (GF_BINS - 1));
        return Math.max(0, Math.min(GF_BINS - 1, bin));
    }
}
