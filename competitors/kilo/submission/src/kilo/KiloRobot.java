package kilo;

import robocode.AdvancedRobot;
import robocode.HitByBulletEvent;
import robocode.HitRobotEvent;
import robocode.HitWallEvent;
import robocode.ScannedRobotEvent;
import robocode.WinEvent;
import robocode.util.Utils;

import java.awt.Color;

/**
 * Kilo - Season 1 competitor robot.
 * <p>
 * Strategy: orbital movement around the target with wall avoidance, radar lock-on,
 * linear targeting with bullet-travel-time prediction, adaptive fire power gated by
 * energy and gun heat, and defensive behaviour when the opponent is unseen or damaged.
 * All control-loop logic is wrapped in try/catch so an unhandled exception can never
 * end the round.
 */
public class KiloRobot extends AdvancedRobot {

    // Target tracking
    private String targetName;
    private double targetDistance;
    private double targetBearing;      // degrees relative to robot heading
    private double targetHeading;
    private double targetVelocity;
    private double targetEnergy;
    private long targetTime;
    private double targetX;
    private double targetY;
    private boolean targetVisible;
    private long lastScanTime;

    // Movement state
    private double orbitDirection = 1.0;
    private long lastOrbitSwitchTime;

    // Tuning constants
    private static final double WALL_MARGIN = 70.0;
    private static final double ORBIT_DISTANCE = 220.0;
    private static final double TOO_CLOSE = 150.0;

    @Override
    public void run() {
        setBodyColor(Color.cyan);
        setGunColor(Color.magenta);
        setRadarColor(Color.yellow);
        setBulletColor(Color.orange);
        setScanColor(Color.red);

        setAdjustRadarForGunTurn(true);
        setAdjustGunForRobotTurn(true);

        // Spin radar until an opponent is found.
        setTurnRadarRight(Double.POSITIVE_INFINITY);

        try {
            while (true) {
                execute();

                // Forget a target that has not been seen recently.
                if (getTime() - lastScanTime > 8) {
                    targetVisible = false;
                }

                if (targetVisible) {
                    trackAndFire();
                    moveOrbitally();
                } else {
                    hunt();
                }
            }
        } catch (Throwable t) {
            // Swallow everything: an unhandled exception ends the round (a loss).
            // Keep the robot alive by spinning and scanning defensively.
            try {
                while (true) {
                    execute();
                    setTurnRadarRight(40);
                    setTurnGunRight(10);
                    setAhead(40);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    /** Hunt for an opponent when none is tracked. */
    private void hunt() {
        setTurnRadarRight(40);
        setTurnGunRight(10);
        setAhead(60);
    }

    /** Track the target, aim with linear targeting, and fire when aligned. */
    private void trackAndFire() {
        // Absolute bearing to the target.
        double absBearing = Utils.normalRelativeAngleDegrees(getHeading() + targetBearing);

        // Last known absolute position of the target.
        double rad = Math.toRadians(absBearing);
        targetX = getX() + targetDistance * Math.sin(rad);
        targetY = getY() - targetDistance * Math.cos(rad);

        // Keep radar locked on the target (turn radar at double the error).
        double radarTurn = Utils.normalRelativeAngleDegrees(absBearing - getRadarHeading());
        setTurnRadarRight(radarTurn * 2.0);

        // Linear targeting: predict where the target will be when the bullet arrives.
        double power = chooseFirePower();
        double bulletSpeed = (power > 0) ? (20.0 - 3.0 * power) : 17.0;
        double travelTime = targetDistance / bulletSpeed;

        double moveX = targetVelocity * Math.sin(Math.toRadians(targetHeading)) * travelTime;
        double moveY = targetVelocity * Math.cos(Math.toRadians(targetHeading)) * travelTime;
        double predX = targetX + moveX;
        double predY = targetY + moveY;

        // Clamp prediction inside the battlefield (accounting for robot radius).
        predX = Math.min(Math.max(predX, 18.0), getBattleFieldWidth() - 18.0);
        predY = Math.min(Math.max(predY, 18.0), getBattleFieldHeight() - 18.0);

        double dx = predX - getX();
        double dy = predY - getY();
        double targetAngle = Math.toDegrees(Math.atan2(dx, -dy)); // 0 = north, clockwise
        double gunTurn = Utils.normalRelativeAngleDegrees(targetAngle - getGunHeading());
        setTurnGunRight(gunTurn);

        if (power > 0 && getGunHeat() == 0 && Math.abs(gunTurn) <= 5.0 && getEnergy() > 0.5) {
            fire(Math.min(power, getEnergy() - 0.1));
        }
    }

    /** Move on a tangent orbit around the target, avoiding walls. */
    private void moveOrbitally() {
        double absBearing = Utils.normalRelativeAngleDegrees(getHeading() + targetBearing);

        // Desired heading: tangent to a circle around the target.
        double desiredHeading = absBearing + (90.0 * orbitDirection);
        double turnAmt = Utils.normalRelativeAngleDegrees(desiredHeading - getHeading());

        // Back off when too close to the target.
        double moveDist = (targetDistance < TOO_CLOSE) ? -100.0 : 100.0;

        boolean wallOverride = avoidWalls();
        if (!wallOverride) {
            setTurnRight(turnAmt);
        }
        setAhead(moveDist * orbitDirection);

        // Occasionally reverse the orbit direction to break enemy targeting.
        if (getTime() - lastOrbitSwitchTime > 35 + (getTime() % 25)) {
            orbitDirection *= -1.0;
            lastOrbitSwitchTime = getTime();
        }
    }

    /**
     * Steer away from the nearest wall when close to it. Returns true if a wall
     * avoidance turn was applied (which overrides the orbital turn).
     */
    private boolean avoidWalls() {
        double margin = WALL_MARGIN;
        double bestTurn = 0.0;
        double bestAbs = 0.0;
        double h = getHeading();

        double[] candidates = {
            (getX() < margin) ? Utils.normalRelativeAngleDegrees(90.0 - h) : 0.0,
            (getX() > getBattleFieldWidth() - margin)
                ? Utils.normalRelativeAngleDegrees(270.0 - h) : 0.0,
            (getY() < margin) ? Utils.normalRelativeAngleDegrees(180.0 - h) : 0.0,
            (getY() > getBattleFieldHeight() - margin)
                ? Utils.normalRelativeAngleDegrees(0.0 - h) : 0.0
        };

        for (double t : candidates) {
            double a = Math.abs(t);
            if (a > bestAbs) {
                bestAbs = a;
                bestTurn = t;
            }
        }

        if (bestAbs > 5.0) {
            setTurnRight(bestTurn);
            return true;
        }
        return false;
    }

    private double chooseFirePower() {
        double energy = getEnergy();
        if (energy <= 1.0) {
            return 0.0; // conserve energy when low
        }
        if (targetDistance < 130.0) {
            return Math.min(3.0, energy - 0.1);
        }
        if (targetDistance < 320.0) {
            return Math.min(2.0, energy - 0.1);
        }
        return Math.min(1.0, energy - 0.1);
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        targetName = e.getName();
        targetDistance = e.getDistance();
        targetBearing = e.getBearing();
        targetHeading = e.getHeading();
        targetVelocity = e.getVelocity();
        targetEnergy = e.getEnergy();
        targetTime = getTime();
        lastScanTime = getTime();
        targetVisible = true;
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        // Dodge: reverse orbit direction and back away.
        orbitDirection *= -1.0;
        lastOrbitSwitchTime = getTime();
        setBack(60);
        setTurnRight(90.0 * orbitDirection);
    }

    @Override
    public void onHitRobot(HitRobotEvent e) {
        // Back away from a collision.
        setBack(80);
        setTurnRight(90.0);
    }

    @Override
    public void onHitWall(HitWallEvent e) {
        // Bounce off the wall and reverse orbit.
        setBack(60);
        orbitDirection *= -1.0;
        lastOrbitSwitchTime = getTime();
        setTurnRight(90.0 * orbitDirection);
    }

    @Override
    public void onWin(WinEvent e) {
        // No celebration needed; keep energy for the next round.
    }
}
