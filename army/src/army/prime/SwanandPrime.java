package army.prime;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;
import robocode.Rules;
import robocode.ScannedRobotEvent;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * SwanandPrime: RoboRumble-class 1v1 duelist combining Multi-Wave Surfing evasion
 * with a Dynamic Clustering (k-Nearest Neighbors + Kernel Density Estimation) GuessFactor gun.
 */
public class SwanandPrime extends ArmyBotBase {
    private static final int SURF_BINS = 47;
    private static final int CENTER_BIN = (SURF_BINS - 1) / 2;
    private static final int MAX_SAMPLES = 900;
    private static final int K_NEIGHBORS = 18;

    private final double[] surfStats = new double[SURF_BINS];
    private final List<EnemyWave> enemyWaves = new ArrayList<>();
    private final List<MyWave> myWaves = new ArrayList<>();
    private final List<ScanSample> samples = new ArrayList<>();
    private final List<Integer> surfDirections = new ArrayList<>();
    private final List<Double> surfAbsBearings = new ArrayList<>();

    private double lastEnemyEnergy = 100.0;
    private double lastEnemyVel = 0.0;
    private String duelTargetName;

    private static final class EnemyWave {
        double fireX;
        double fireY;
        long fireTime;
        double bulletVelocity;
        double directAngle;
        double distanceTraveled;
        int direction;
    }

    private static final class MyWave {
        double startX;
        double startY;
        double startBearing;
        double speed;
        long fireTime;
        int direction;
        double normDist;
        double normLatVel;
        double normAccel;
        double normWall;
    }

    private static final class ScanSample {
        final double normDist;
        final double normLatVel;
        final double normAccel;
        final double normWall;
        final double guessFactor;

        ScanSample(double normDist, double normLatVel, double normAccel, double normWall, double gf) {
            this.normDist = normDist;
            this.normLatVel = normLatVel;
            this.normAccel = normAccel;
            this.normWall = normWall;
            this.guessFactor = gf;
        }

        double distanceSq(double d, double lv, double acc, double w) {
            double dd = (normDist - d) * 1.4;
            double dl = (normLatVel - lv) * 1.8;
            double da = (normAccel - acc) * 1.2;
            double dw = (normWall - w) * 1.0;
            return dd * dd + dl * dl + da * da + dw * dw;
        }
    }

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(15, 25, 45), new Color(0, 240, 255), Color.WHITE, new Color(0, 255, 200));
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            updateWaves();
            EnemySnapshot target = selectClosestHostile();

            if (getOthers() <= 1 && !enemyWaves.isEmpty()) {
                doWaveSurfing();
            } else if (target != null) {
                double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
                GeoMath.moveSmoothToward(
                        this, bearing + moveOrientation * (Math.PI / 2.0),
                        moveOrientation, 150.0, 24.0, 105.0);
            }

            if (target != null) {
                fireKnnGun(target);
            }

            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        super.onScannedRobot(e);
        if (isAlly(e.getName())) {
            return;
        }
        if (duelTargetName == null || !duelTargetName.equals(e.getName())) {
            if (getOthers() <= 1) {
                duelTargetName = e.getName();
                lastEnemyEnergy = e.getEnergy();
            }
        }

        double absBearing = getHeadingRadians() + e.getBearingRadians();
        double lateralVelocity = getVelocity() * Math.sin(e.getBearingRadians());
        surfDirections.add(0, lateralVelocity >= 0 ? 1 : -1);
        surfAbsBearings.add(0, absBearing + Math.PI);
        if (surfDirections.size() > 10) {
            surfDirections.remove(surfDirections.size() - 1);
            surfAbsBearings.remove(surfAbsBearings.size() - 1);
        }

        double bulletPower = lastEnemyEnergy - e.getEnergy();
        if (e.getName().equals(duelTargetName)
                && bulletPower > 0.099 && bulletPower < 3.001
                && surfDirections.size() > 2) {
            EnemyWave ew = new EnemyWave();
            ew.fireTime = getTime() - 1;
            ew.bulletVelocity = Rules.getBulletSpeed(bulletPower);
            ew.distanceTraveled = ew.bulletVelocity;
            ew.direction = surfDirections.get(2);
            ew.directAngle = surfAbsBearings.get(2);
            EnemySnapshot snap = getEnemy(e.getName());
            if (snap != null) {
                ew.fireX = snap.x;
                ew.fireY = snap.y;
                enemyWaves.add(ew);
            }
        }
        if (e.getName().equals(duelTargetName)) {
            lastEnemyEnergy = e.getEnergy();
        }
    }

    private void updateWaves() {
        for (int i = 0; i < enemyWaves.size(); i++) {
            EnemyWave ew = enemyWaves.get(i);
            ew.distanceTraveled = (getTime() - ew.fireTime) * ew.bulletVelocity;
            if (ew.distanceTraveled > GeoMath.distance(getX(), getY(), ew.fireX, ew.fireY) + 50.0) {
                enemyWaves.remove(i);
                i--;
            }
        }
    }

    private EnemyWave getClosestSurfableWave() {
        double closestDist = Double.POSITIVE_INFINITY;
        EnemyWave surfWave = null;
        for (EnemyWave ew : enemyWaves) {
            double dist = GeoMath.distance(getX(), getY(), ew.fireX, ew.fireY) - ew.distanceTraveled;
            if (dist > ew.bulletVelocity && dist < closestDist) {
                surfWave = ew;
                closestDist = dist;
            }
        }
        return surfWave;
    }

    private static double maxEscapeAngle(double velocity) {
        return Math.asin(8.0 / Math.max(8.1, velocity));
    }

    private static int getFactorIndex(EnemyWave ew, Point2D.Double targetLocation) {
        double offsetAngle = Utils.normalRelativeAngle(
                GeoMath.angleBetween(ew.fireX, ew.fireY, targetLocation.x, targetLocation.y)
                        - ew.directAngle);
        double factor = offsetAngle / maxEscapeAngle(ew.bulletVelocity) * ew.direction;
        return (int) GeoMath.clamp(Math.round(factor * CENTER_BIN + CENTER_BIN), 0, SURF_BINS - 1);
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        if (enemyWaves.isEmpty()) {
            return;
        }
        Point2D.Double hitLoc = new Point2D.Double(getX(), getY());
        EnemyWave hitWave = null;
        for (EnemyWave ew : enemyWaves) {
            if (Math.abs(ew.distanceTraveled - GeoMath.distance(getX(), getY(), ew.fireX, ew.fireY)) < 55.0
                    && Math.abs(Rules.getBulletSpeed(e.getBullet().getPower()) - ew.bulletVelocity) < 0.01) {
                hitWave = ew;
                break;
            }
        }
        if (hitWave != null) {
            int index = getFactorIndex(hitWave, hitLoc);
            for (int x = 0; x < SURF_BINS; x++) {
                surfStats[x] += 1.0 / (Math.pow(index - x, 2) + 1.0);
            }
            enemyWaves.remove(hitWave);
        }
    }

    private Point2D.Double predictPosition(EnemyWave surfWave, int direction) {
        Point2D.Double predicted = new Point2D.Double(getX(), getY());
        double predictedVel = getVelocity();
        double predictedHeading = getHeadingRadians();
        int counter = 0;

        do {
            double desiredAngle = GeoMath.angleBetween(
                    surfWave.fireX, surfWave.fireY, predicted.x, predicted.y)
                    + direction * (Math.PI / 2.0);
            double moveAngle = GeoMath.wallSmooth(
                    predicted.x, predicted.y, desiredAngle, direction,
                    155.0, 22.0, getBattleFieldWidth(), getBattleFieldHeight());
            double moveDir = 1.0;
            double turnAngle = Utils.normalRelativeAngle(moveAngle - predictedHeading);
            if (Math.abs(turnAngle) > Math.PI / 2.0) {
                turnAngle = Utils.normalRelativeAngle(turnAngle + Math.PI);
                moveDir = -1.0;
            }
            double maxTurning = Math.PI / 720.0 * (40.0 - 3.0 * Math.abs(predictedVel));
            predictedHeading = Utils.normalRelativeAngle(
                    predictedHeading + GeoMath.clamp(turnAngle, -maxTurning, maxTurning));
            predictedVel += (predictedVel * moveDir < 0 ? 2.0 * moveDir : moveDir);
            predictedVel = GeoMath.clamp(predictedVel, -8.0, 8.0);
            predicted = GeoMath.project(predicted.x, predicted.y, predictedHeading, predictedVel);
            counter++;
        } while (GeoMath.distance(surfWave.fireX, surfWave.fireY, predicted.x, predicted.y)
                >= surfWave.distanceTraveled + counter * surfWave.bulletVelocity + surfWave.bulletVelocity
                && counter < 450);

        return predicted;
    }

    private void doWaveSurfing() {
        EnemyWave surfWave = getClosestSurfableWave();
        if (surfWave == null) {
            return;
        }
        int leftIdx = getFactorIndex(surfWave, predictPosition(surfWave, -1));
        int rightIdx = getFactorIndex(surfWave, predictPosition(surfWave, 1));
        int chosenDir = surfStats[leftIdx] < surfStats[rightIdx] ? -1 : 1;

        double goAngle = GeoMath.angleBetween(surfWave.fireX, surfWave.fireY, getX(), getY())
                + chosenDir * (Math.PI / 2.0);
        GeoMath.moveSmoothToward(this, goAngle, chosenDir, 155.0, 22.0, 100.0);
    }

    private void fireKnnGun(EnemySnapshot target) {
        double power = TargetingEngine.chooseBulletPower(
                target.distance, getEnergy(), target.energy);
        double speed = Rules.getBulletSpeed(power);
        double absBearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);

        // Resolve arriving virtual/real waves into k-NN samples
        Iterator<MyWave> it = myWaves.iterator();
        while (it.hasNext()) {
            MyWave w = it.next();
            double traveled = (getTime() - w.fireTime) * w.speed;
            if (traveled >= GeoMath.distance(w.startX, w.startY, target.x, target.y) - 10.0) {
                double hitBearing = GeoMath.angleBetween(w.startX, w.startY, target.x, target.y);
                double offset = Utils.normalRelativeAngle(hitBearing - w.startBearing);
                double gf = GeoMath.clamp(offset / maxEscapeAngle(w.speed) * w.direction, -1.0, 1.0);
                samples.add(new ScanSample(w.normDist, w.normLatVel, w.normAccel, w.normWall, gf));
                if (samples.size() > MAX_SAMPLES) {
                    samples.remove(0);
                }
                it.remove();
            }
        }

        double normDist = GeoMath.clamp(target.distance / 800.0, 0.0, 1.2);
        double latVel = target.velocity * Math.sin(target.heading - absBearing);
        double normLatVel = GeoMath.clamp(Math.abs(latVel) / 8.0, 0.0, 1.0);
        double normAccel = GeoMath.clamp((target.velocity - lastEnemyVel) / 2.0, -1.0, 1.0);
        lastEnemyVel = target.velocity;
        double minWall = Math.min(
                Math.min(target.x, getBattleFieldWidth() - target.x),
                Math.min(target.y, getBattleFieldHeight() - target.y));
        double normWall = GeoMath.clamp(minWall / 400.0, 0.0, 1.0);

        double bestGf = selectKnnGuessFactor(normDist, normLatVel, normAccel, normWall);
        int enemyDir = latVel >= 0 ? 1 : -1;
        double aimAngle = Utils.normalAbsoluteAngle(absBearing + enemyDir * bestGf * maxEscapeAngle(speed));

        hudTarget = target;
        hudAimAngle = aimAngle;
        hudBlockedByAlly = isFriendlyInLineOfFire(aimAngle, target.distance, power);

        setTurnGunRightRadians(Utils.normalRelativeAngle(aimAngle - getGunHeadingRadians()));
        if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) <= 0.075
                && getEnergy() > power + 0.1 && !hudBlockedByAlly) {
            setFire(power);
        }

        MyWave mw = new MyWave();
        mw.startX = getX();
        mw.startY = getY();
        mw.startBearing = absBearing;
        mw.speed = speed;
        mw.fireTime = getTime();
        mw.direction = enemyDir;
        mw.normDist = normDist;
        mw.normLatVel = normLatVel;
        mw.normAccel = normAccel;
        mw.normWall = normWall;
        myWaves.add(mw);
    }

    private double selectKnnGuessFactor(double d, double lv, double acc, double w) {
        if (samples.size() < 12) {
            return 0.45;
        }
        int n = samples.size();
        int k = Math.min(K_NEIGHBORS, n);
        ScanSample[] nearest = new ScanSample[k];
        double[] nearestDist = new double[k];
        for (int i = 0; i < k; i++) {
            nearestDist[i] = Double.POSITIVE_INFINITY;
        }

        for (int i = 0; i < n; i++) {
            ScanSample s = samples.get(i);
            double distSq = s.distanceSq(d, lv, acc, w);
            if (distSq < nearestDist[k - 1]) {
                int pos = k - 1;
                while (pos > 0 && distSq < nearestDist[pos - 1]) {
                    nearestDist[pos] = nearestDist[pos - 1];
                    nearest[pos] = nearest[pos - 1];
                    pos--;
                }
                nearestDist[pos] = distSq;
                nearest[pos] = s;
            }
        }

        // Kernel Density Estimation over candidate GuessFactors [-1.0 .. +1.0]
        double bestGf = 0.0;
        double bestDensity = -1.0;
        for (int i = 0; i < k; i++) {
            if (nearest[i] == null) {
                continue;
            }
            double candGf = nearest[i].guessFactor;
            double density = 0.0;
            for (int j = 0; j < k; j++) {
                if (nearest[j] == null) {
                    continue;
                }
                double diff = (candGf - nearest[j].guessFactor) / 0.14;
                density += Math.exp(-0.5 * diff * diff);
            }
            if (density > bestDensity) {
                bestDensity = density;
                bestGf = candGf;
            }
        }
        return bestGf;
    }

    @Override
    public void onPaint(Graphics2D g) {
        g.setColor(new Color(0, 240, 255, 140));
        for (EnemyWave ew : enemyWaves) {
            int r = (int) ew.distanceTraveled;
            g.drawOval((int) (ew.fireX - r), (int) (ew.fireY - r), r * 2, r * 2);
        }
        g.drawString("k-NN SAMPLES: " + samples.size(), (int) getX() - 48, (int) getY() + 34);
        drawTargetLine(g, selectClosestHostile(), Color.CYAN);
    }
}
