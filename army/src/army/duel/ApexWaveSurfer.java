package army.duel;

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
 * Elite 1v1 duelist combining True Wave Surfing evasion with a segmented GuessFactor gun.
 */
public class ApexWaveSurfer extends ArmyBotBase {
    private static final int BINS = 47;
    private static final int CENTER_BIN = (BINS - 1) / 2;

    private final double[] surfStats = new double[BINS];
    private final double[][][] gfStats = new double[4][3][BINS];
    private final List<EnemyWave> enemyWaves = new ArrayList<>();
    private final List<GuessWave> myWaves = new ArrayList<>();
    private final List<Integer> surfDirections = new ArrayList<>();
    private final List<Double> surfAbsBearings = new ArrayList<>();

    private double lastEnemyEnergy = 100.0;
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

    private static final class GuessWave {
        double startX;
        double startY;
        double startBearing;
        double speed;
        long fireTime;
        int direction;
        double[] segment;
    }

    @Override
    protected void configureColors() {
        setBodyColor(Color.WHITE);
        setGunColor(new Color(20, 90, 220));
        setRadarColor(Color.BLUE);
        setBulletColor(Color.CYAN);
        setScanColor(Color.WHITE);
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
                        moveOrientation, 150.0, 24.0, 100.0);
            }

            if (target != null) {
                fireGuessFactorGun(target);
            }

            updateRadar(target);
            execute();
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        super.onScannedRobot(e);
        if (isTeammate(e.getName())) {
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

    private static double maxEscapeAngle(double bulletVelocity) {
        return Math.asin(8.0 / Math.max(8.1, bulletVelocity));
    }

    private static int getFactorIndex(EnemyWave ew, Point2D.Double targetLocation) {
        double offsetAngle = Utils.normalRelativeAngle(
                GeoMath.angleBetween(ew.fireX, ew.fireY, targetLocation.x, targetLocation.y)
                        - ew.directAngle);
        double factor = offsetAngle / maxEscapeAngle(ew.bulletVelocity) * ew.direction;
        int idx = (int) Math.round(factor * CENTER_BIN + CENTER_BIN);
        return (int) GeoMath.clamp(idx, 0, BINS - 1);
    }

    private void logHit(EnemyWave ew, Point2D.Double hitLoc) {
        int index = getFactorIndex(ew, hitLoc);
        for (int x = 0; x < BINS; x++) {
            surfStats[x] += 1.0 / (Math.pow(index - x, 2) + 1.0);
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        if (enemyWaves.isEmpty()) {
            return;
        }
        Point2D.Double hitLoc = new Point2D.Double(getX(), getY());
        EnemyWave hitWave = null;
        for (EnemyWave ew : enemyWaves) {
            if (Math.abs(ew.distanceTraveled - GeoMath.distance(getX(), getY(), ew.fireX, ew.fireY)) < 50.0
                    && Math.abs(Rules.getBulletSpeed(e.getBullet().getPower()) - ew.bulletVelocity) < 0.01) {
                hitWave = ew;
                break;
            }
        }
        if (hitWave != null) {
            logHit(hitWave, hitLoc);
            enemyWaves.remove(hitWave);
        }
    }

    private Point2D.Double predictPosition(EnemyWave surfWave, int direction) {
        Point2D.Double predicted = new Point2D.Double(getX(), getY());
        double predictedVel = getVelocity();
        double predictedHeading = getHeadingRadians();
        int counter = 0;
        boolean intercepted = false;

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

            if (GeoMath.distance(surfWave.fireX, surfWave.fireY, predicted.x, predicted.y)
                    < surfWave.distanceTraveled + counter * surfWave.bulletVelocity + surfWave.bulletVelocity) {
                intercepted = true;
            }
        } while (!intercepted && counter < 500);

        return predicted;
    }

    private double checkDanger(EnemyWave surfWave, int direction) {
        int index = getFactorIndex(surfWave, predictPosition(surfWave, direction));
        return surfStats[index];
    }

    private void doWaveSurfing() {
        EnemyWave surfWave = getClosestSurfableWave();
        if (surfWave == null) {
            return;
        }
        double dangerLeft = checkDanger(surfWave, -1);
        double dangerRight = checkDanger(surfWave, 1);
        int chosenDir = dangerLeft < dangerRight ? -1 : 1;

        double goAngle = GeoMath.angleBetween(surfWave.fireX, surfWave.fireY, getX(), getY())
                + chosenDir * (Math.PI / 2.0);
        GeoMath.moveSmoothToward(this, goAngle, chosenDir, 155.0, 22.0, 100.0);
    }

    private void fireGuessFactorGun(EnemySnapshot target) {
        double power = TargetingEngine.chooseBulletPower(
                target.distance, getEnergy(), target.energy);
        double speed = Rules.getBulletSpeed(power);
        double absBearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);

        // Update previous GuessWaves
        Iterator<GuessWave> it = myWaves.iterator();
        while (it.hasNext()) {
            GuessWave w = it.next();
            double traveled = (getTime() - w.fireTime) * w.speed;
            if (traveled >= GeoMath.distance(w.startX, w.startY, target.x, target.y) - 10.0) {
                double hitBearing = GeoMath.angleBetween(w.startX, w.startY, target.x, target.y);
                double offset = Utils.normalRelativeAngle(hitBearing - w.startBearing);
                double factor = GeoMath.clamp(
                        offset / maxEscapeAngle(w.speed) * w.direction, -1.0, 1.0);
                int idx = (int) GeoMath.clamp(Math.round(factor * CENTER_BIN + CENTER_BIN), 0, BINS - 1);
                w.segment[idx] += 1.0;
                it.remove();
            }
        }

        int distIdx = (int) GeoMath.clamp(target.distance / 220.0, 0, 3);
        double latVel = Math.abs(target.velocity * Math.sin(target.heading - absBearing));
        int velIdx = (int) GeoMath.clamp(latVel / 3.0, 0, 2);
        double[] segment = gfStats[distIdx][velIdx];

        int bestIdx = CENTER_BIN;
        for (int i = 0; i < BINS; i++) {
            if (segment[i] > segment[bestIdx]) {
                bestIdx = i;
            }
        }
        double guessFactor = (double) (bestIdx - CENTER_BIN) / CENTER_BIN;
        int enemyDir = (target.velocity * Math.sin(target.heading - absBearing)) >= 0 ? 1 : -1;
        double angleOffset = enemyDir * guessFactor * maxEscapeAngle(speed);

        double gunTurn = Utils.normalRelativeAngle(absBearing - getGunHeadingRadians() + angleOffset);
        setTurnGunRightRadians(gunTurn);

        if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) < 0.08
                && getEnergy() > power + 0.1) {
            setFire(power);
            GuessWave gw = new GuessWave();
            gw.startX = getX();
            gw.startY = getY();
            gw.startBearing = absBearing;
            gw.speed = speed;
            gw.fireTime = getTime();
            gw.direction = enemyDir;
            gw.segment = segment;
            myWaves.add(gw);
        }
    }

    @Override
    public void onPaint(Graphics2D g) {
        g.setColor(new Color(0, 180, 255, 160));
        for (EnemyWave ew : enemyWaves) {
            int r = (int) ew.distanceTraveled;
            g.drawOval((int) (ew.fireX - r), (int) (ew.fireY - r), r * 2, r * 2);
        }
        drawTargetLine(g, selectClosestHostile(), Color.WHITE);
    }
}
