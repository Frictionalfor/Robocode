package army.duel;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.Rules;
import robocode.ScannedRobotEvent;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pattern-Matching duelist and melee survivor. Logs each enemy's velocity/turn history,
 * matches recent movement signatures to replay future trajectories, and navigates via
 * Minimum-Risk point sampling.
 */
public class ChronoMatcher extends ArmyBotBase {
    private static final int MAX_HISTORY = 3000;
    private static final int PATTERN_LEN = 8;

    private final Map<String, List<MotionFrame>> histories = new HashMap<>();
    private Point2D.Double destination;

    private static final class MotionFrame {
        final double velocity;
        final double deltaHeading;

        MotionFrame(double velocity, double deltaHeading) {
            this.velocity = velocity;
            this.deltaHeading = deltaHeading;
        }
    }

    @Override
    protected void configureColors() {
        setBodyColor(new Color(20, 20, 25));
        setGunColor(new Color(255, 200, 0));
        setRadarColor(Color.YELLOW);
        setBulletColor(Color.YELLOW);
        setScanColor(Color.ORANGE);
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);
        destination = new Point2D.Double(getX(), getY());

        while (true) {
            EnemySnapshot target = selectClosestHostile();
            doMinimumRiskMovement(target);

            if (target != null) {
                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                double aimAngle = patternMatchAim(target, power);
                setTurnGunRightRadians(Utils.normalRelativeAngle(aimAngle - getGunHeadingRadians()));
                if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) < 0.06
                        && getEnergy() > power + 0.1) {
                    setFire(power);
                }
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
        EnemySnapshot snap = getEnemy(e.getName());
        if (snap == null) {
            return;
        }
        List<MotionFrame> log = histories.computeIfAbsent(e.getName(), k -> new ArrayList<>());
        log.add(new MotionFrame(snap.velocity, snap.deltaHeading));
        if (log.size() > MAX_HISTORY) {
            log.remove(0);
        }
    }

    private double patternMatchAim(EnemySnapshot target, double bulletPower) {
        List<MotionFrame> log = histories.get(target.name);
        if (log == null || log.size() < PATTERN_LEN * 3) {
            return TargetingEngine.circularAim(
                    getX(), getY(), target, bulletPower,
                    getBattleFieldWidth(), getBattleFieldHeight());
        }

        int n = log.size();
        int bestStart = -1;
        double bestErr = Double.POSITIVE_INFINITY;
        int searchLimit = n - PATTERN_LEN - 25;

        for (int i = 0; i < searchLimit; i++) {
            double err = 0.0;
            for (int k = 0; k < PATTERN_LEN; k++) {
                MotionFrame hist = log.get(i + k);
                MotionFrame recent = log.get(n - PATTERN_LEN + k);
                err += Math.abs(hist.velocity - recent.velocity)
                        + 18.0 * Math.abs(hist.deltaHeading - recent.deltaHeading);
                if (err >= bestErr) {
                    break;
                }
            }
            if (err < bestErr) {
                bestErr = err;
                bestStart = i + PATTERN_LEN;
            }
        }

        if (bestStart < 0 || bestErr > 28.0) {
            return TargetingEngine.circularAim(
                    getX(), getY(), target, bulletPower,
                    getBattleFieldWidth(), getBattleFieldHeight());
        }

        double bulletSpeed = Rules.getBulletSpeed(GeoMath.clamp(bulletPower, 0.1, 3.0));
        double predX = target.x;
        double predY = target.y;
        double predHeading = target.heading;
        double fieldW = getBattleFieldWidth();
        double fieldH = getBattleFieldHeight();

        int idx = bestStart;
        for (int t = 1; t < 110 && idx < n; t++, idx++) {
            MotionFrame mf = log.get(idx);
            predHeading += mf.deltaHeading;
            predX += Math.sin(predHeading) * mf.velocity;
            predY += Math.cos(predHeading) * mf.velocity;
            if (predX < 18.0 || predY < 18.0 || predX > fieldW - 18.0 || predY > fieldH - 18.0) {
                Point2D.Double c = GeoMath.clampToField(predX, predY, 18.0, fieldW, fieldH);
                predX = c.x;
                predY = c.y;
                break;
            }
            if (t * bulletSpeed >= GeoMath.distance(getX(), getY(), predX, predY)) {
                break;
            }
        }

        return GeoMath.angleBetween(getX(), getY(), predX, predY);
    }

    private void doMinimumRiskMovement(EnemySnapshot primary) {
        if (destination != null && GeoMath.distance(getX(), getY(), destination.x, destination.y) > 25.0) {
            double angle = GeoMath.angleBetween(getX(), getY(), destination.x, destination.y);
            GeoMath.setBackAsFront(this, angle, GeoMath.distance(getX(), getY(), destination.x, destination.y));
            return;
        }

        double fieldW = getBattleFieldWidth();
        double fieldH = getBattleFieldHeight();
        double bestRisk = Double.POSITIVE_INFINITY;
        Point2D.Double bestPt = new Point2D.Double(fieldW / 2.0, fieldH / 2.0);

        for (int i = 0; i < 18; i++) {
            double ang = (2.0 * Math.PI * i) / 18.0;
            double dist = 120.0 + (i % 3) * 25.0;
            Point2D.Double cand = GeoMath.project(getX(), getY(), ang, dist);
            if (cand.x < 34.0 || cand.y < 34.0 || cand.x > fieldW - 34.0 || cand.y > fieldH - 34.0) {
                continue;
            }

            double risk = 0.0;
            for (EnemySnapshot e : getAllEnemies()) {
                if (!e.alive || e.teammate) {
                    continue;
                }
                double d = Math.max(40.0, GeoMath.distance(cand.x, cand.y, e.x, e.y));
                // Penalize proximity and running straight toward/away from primary threat
                double angleToEnemy = GeoMath.angleBetween(getX(), getY(), e.x, e.y);
                double perpFactor = 1.0 + Math.abs(Math.cos(angleToEnemy - ang));
                risk += (e.energy / 100.0 + 0.5) * perpFactor / (d * d) * 100000.0;
            }
            // Slight penalty for sitting near center in melee
            if (getOthers() > 2) {
                double dCenter = GeoMath.distance(cand.x, cand.y, fieldW / 2.0, fieldH / 2.0);
                risk += Math.max(0.0, 200.0 - dCenter) * 0.002;
            }
            if (primary != null && GeoMath.distance(cand.x, cand.y, primary.x, primary.y) < 130.0) {
                risk += 5.0;
            }

            if (risk < bestRisk) {
                bestRisk = risk;
                bestPt = cand;
            }
        }

        destination = bestPt;
        double moveAngle = GeoMath.angleBetween(getX(), getY(), destination.x, destination.y);
        GeoMath.setBackAsFront(this, moveAngle, GeoMath.distance(getX(), getY(), destination.x, destination.y));
    }

    @Override
    public void onPaint(Graphics2D g) {
        if (destination != null) {
            g.setColor(Color.YELLOW);
            g.drawOval((int) destination.x - 10, (int) destination.y - 10, 20, 20);
        }
        drawTargetLine(g, selectClosestHostile(), Color.ORANGE);
    }
}
