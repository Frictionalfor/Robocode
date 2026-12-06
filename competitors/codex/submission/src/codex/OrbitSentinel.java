package codex;

import robocode.AdvancedRobot;
import robocode.HitByBulletEvent;
import robocode.HitRobotEvent;
import robocode.HitWallEvent;
import robocode.Rules;
import robocode.ScannedRobotEvent;

import java.awt.Color;

/** Range-controlled lateral movement with turn-aware predictive fire. */
public class OrbitSentinel extends AdvancedRobot {
    private static final double DESIRED_RANGE = 245.0;
    private static final double TRAVEL_STEP = 115.0;
    private static final double EDGE_BUFFER = 72.0;

    private int direction = 1;
    private long lastScan = -1L;
    private double enemyX;
    private double enemyY;
    private double enemyHeading;
    private double enemyVelocity;
    private double enemyTurnRate;
    private double enemyEnergy;
    private double pendingPower;

    @Override
    public void run() {
        setBodyColor(new Color(26, 57, 65));
        setGunColor(new Color(206, 105, 54));
        setRadarColor(new Color(238, 194, 88));
        setBulletColor(new Color(244, 222, 123));

        setAdjustGunForRobotTurn(true);
        setAdjustRadarForRobotTurn(true);
        setAdjustRadarForGunTurn(true);
        setMaxVelocity(7.5);
        setTurnRadarRightRadians(2.0 * Math.PI);
        setAhead(TRAVEL_STEP);

        while (true) {
            if (lastScan < 0L || getTime() - lastScan > 3L) {
                setTurnRadarRightRadians(2.0 * Math.PI);
            }
            if (Math.abs(getDistanceRemaining()) < 14.0) {
                setTurnRight(28.0 * direction);
                setAhead(TRAVEL_STEP);
            }
            if (pendingPower > 0.0 && getGunHeat() == 0.0
                    && Math.abs(getGunTurnRemainingRadians()) < 0.05) {
                setFire(pendingPower);
                pendingPower = 0.0;
            }
            execute();
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent event) {
        long now = getTime();
        if (Math.abs(event.getVelocity()) < 0.1) {
            enemyTurnRate = 0.0;
        } else if (lastScan >= 0L && now > lastScan) {
            double observedTurn = normalize(event.getHeadingRadians() - enemyHeading) / (now - lastScan);
            double turnLimit = Rules.getTurnRateRadians(event.getVelocity());
            enemyTurnRate = clamp(observedTurn, -turnLimit, turnLimit);
        } else {
            enemyTurnRate = 0.0;
        }
        lastScan = now;
        enemyHeading = event.getHeadingRadians();
        enemyVelocity = event.getVelocity();
        enemyEnergy = event.getEnergy();

        double absoluteBearing = getHeadingRadians() + event.getBearingRadians();
        enemyX = getX() + Math.sin(absoluteBearing) * event.getDistance();
        enemyY = getY() + Math.cos(absoluteBearing) * event.getDistance();

        double radarOffset = normalize(absoluteBearing - getRadarHeadingRadians());
        if (Math.abs(radarOffset) < 0.01) {
            radarOffset = 0.02;
        }
        setTurnRadarRightRadians(2.0 * radarOffset);

        steerAround(event.getDistance(), absoluteBearing);
        aimAtPredictedPoint(event.getDistance());
    }

    private void steerAround(double distance, double absoluteBearing) {
        double correction = clamp((DESIRED_RANGE - distance) * 0.0021, -0.52, 0.52);
        double desired = absoluteBearing + direction * (Math.PI / 2.0 + correction);

        double nextX = getX() + Math.sin(desired) * TRAVEL_STEP;
        double nextY = getY() + Math.cos(desired) * TRAVEL_STEP;
        if (nextX < EDGE_BUFFER || nextX > getBattleFieldWidth() - EDGE_BUFFER
                || nextY < EDGE_BUFFER || nextY > getBattleFieldHeight() - EDGE_BUFFER) {
            desired = Math.atan2(getBattleFieldWidth() / 2.0 - getX(),
                    getBattleFieldHeight() / 2.0 - getY()) + direction * 0.28;
        }

        double turn = normalize(desired - getHeadingRadians());
        double distanceToTravel = TRAVEL_STEP;
        if (Math.abs(turn) > Math.PI / 2.0) {
            turn = normalize(turn + Math.PI);
            distanceToTravel = -distanceToTravel;
        }
        setTurnRightRadians(turn);
        setAhead(distanceToTravel);
    }

    private void aimAtPredictedPoint(double distance) {
        double power = clamp(470.0 / Math.max(distance, 1.0), 0.55, 2.8);
        if (getEnergy() < 28.0) {
            power = Math.min(power, 1.35);
        }
        if (getEnergy() < 11.0) {
            power = Math.min(power, 0.65);
        }
        if (enemyEnergy < 4.0) {
            power = Math.min(power, 1.0);
        }
        if (getEnergy() <= power + 0.5) {
            pendingPower = 0.0;
            return;
        }

        double bulletSpeed = Rules.getBulletSpeed(power);
        int flightTicks = (int) Math.ceil(clamp(distance / bulletSpeed, 1.0, 100.0));
        double projectedX = enemyX;
        double projectedY = enemyY;
        double velocityX = Math.sin(enemyHeading) * enemyVelocity;
        double velocityY = Math.cos(enemyHeading) * enemyVelocity;
        double turnCos = Math.cos(enemyTurnRate);
        double turnSin = Math.sin(enemyTurnRate);
        double lowX = EDGE_BUFFER / 2.0;
        double highX = getBattleFieldWidth() - lowX;
        double lowY = EDGE_BUFFER / 2.0;
        double highY = getBattleFieldHeight() - lowY;

        for (int tick = 0; tick < flightTicks; tick++) {
            projectedX += velocityX;
            projectedY += velocityY;
            if (projectedX < lowX) {
                projectedX = 2.0 * lowX - projectedX;
                velocityX = Math.abs(velocityX);
            } else if (projectedX > highX) {
                projectedX = 2.0 * highX - projectedX;
                velocityX = -Math.abs(velocityX);
            }
            if (projectedY < lowY) {
                projectedY = 2.0 * lowY - projectedY;
                velocityY = Math.abs(velocityY);
            } else if (projectedY > highY) {
                projectedY = 2.0 * highY - projectedY;
                velocityY = -Math.abs(velocityY);
            }
            double nextXVelocity = velocityX * turnCos + velocityY * turnSin;
            double nextYVelocity = velocityY * turnCos - velocityX * turnSin;
            velocityX = nextXVelocity;
            velocityY = nextYVelocity;
        }

        double aimAngle = Math.atan2(projectedX - getX(), projectedY - getY());
        setTurnGunRightRadians(normalize(aimAngle - getGunHeadingRadians()));
        pendingPower = power;
    }

    @Override
    public void onHitByBullet(HitByBulletEvent event) {
        direction = -direction;
    }

    @Override
    public void onHitRobot(HitRobotEvent event) {
        direction = -direction;
        setTurnRight(55.0 * direction);
        setBack(90.0);
    }

    @Override
    public void onHitWall(HitWallEvent event) {
        direction = -direction;
        double towardCenter = Math.atan2(getBattleFieldWidth() / 2.0 - getX(),
                getBattleFieldHeight() / 2.0 - getY());
        setTurnRightRadians(normalize(towardCenter - getHeadingRadians()));
        setAhead(TRAVEL_STEP);
    }

    private static double normalize(double angle) {
        while (angle > Math.PI) {
            angle -= Math.PI * 2.0;
        }
        while (angle < -Math.PI) {
            angle += Math.PI * 2.0;
        }
        return angle;
    }

    private static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }
}
