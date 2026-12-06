import robocode.AdvancedRobot;
import robocode.HitByBulletEvent;
import robocode.HitRobotEvent;
import robocode.HitWallEvent;
import robocode.ScannedRobotEvent;

import java.awt.Color;

public class CopilotPulse extends AdvancedRobot {
    private int direction = 1;
    private int noScanTicks;
    private double enemyX;
    private double enemyY;
    private double enemyHeading;
    private double enemyVelocity;
    private long lastChangeTick;

    @Override
    public void run() {
        setBodyColor(new Color(25, 95, 180));
        setGunColor(new Color(40, 165, 220));
        setRadarColor(new Color(200, 230, 255));
        setScanColor(new Color(255, 220, 80));
        setBulletColor(new Color(255, 180, 40));
        setAdjustRadarForGunTurn(true);
        setAdjustRadarForRobotTurn(true);
        setAdjustGunForRobotTurn(true);

        while (true) {
            noScanTicks++;
            if (noScanTicks > 8) {
                setTurnRadarRight(50);
            }
            move();
            execute();
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent event) {
        try {
            noScanTicks = 0;
            double enemyBearing = getHeadingRadians() + event.getBearingRadians();
            enemyX = getX() + Math.sin(enemyBearing) * event.getDistance();
            enemyY = getY() + Math.cos(enemyBearing) * event.getDistance();
            enemyHeading = event.getHeadingRadians();
            enemyVelocity = event.getVelocity();

            double radarTurn = normalize(enemyBearing - getRadarHeadingRadians());
            setTurnRadarRightRadians(radarTurn + 0.20 * Math.signum(radarTurn));

            aimAndFire(event);
            move();
        } catch (RuntimeException exception) {
            setTurnRadarRight(35);
        }
    }

    private void aimAndFire(ScannedRobotEvent event) {
        if (getEnergy() < 0.60) {
            return;
        }

        double distance = event.getDistance();
        double power = distance > 500 ? 0.8 :
                       distance > 320 ? 1.2 :
                       distance > 180 ? 2.0 : 2.8;
        power = Math.min(power, getEnergy() / 4.0);
        power = Math.max(0.1, power);

        double bulletSpeed = 20.0 - 3.0 * power;
        double predictedX = enemyX;
        double predictedY = enemyY;

        for (int tick = 1; tick <= 30; tick++) {
            predictedX += Math.sin(enemyHeading) * enemyVelocity;
            predictedY += Math.cos(enemyHeading) * enemyVelocity;
            predictedX = clamp(predictedX, 18, getBattleFieldWidth() - 18);
            predictedY = clamp(predictedY, 18, getBattleFieldHeight() - 18);

            double travel = Math.hypot(predictedX - getX(), predictedY - getY());
            if (travel <= bulletSpeed * tick) {
                break;
            }
        }

        double gunBearing = Math.atan2(predictedX - getX(), predictedY - getY());
        double gunTurn = normalize(gunBearing - getGunHeadingRadians());
        setTurnGunRightRadians(gunTurn);
        if (getGunHeat() == 0.0 && Math.abs(gunTurn) < 0.10) {
            setFire(power);
        }
    }

    private void move() {
        double oldDirection = direction;
        long now = getTime();

        if (now - lastChangeTick > 18 + (getTime() % 13)) {
            if (Math.abs(enemyX - getX()) < 60 || Math.abs(enemyY - getY()) < 60) {
                direction = -direction;
                lastChangeTick = now;
            }
        }

        double margin = 125;
        double desiredHeading;
        if (getX() < margin) {
            desiredHeading = Math.PI / 2.0;
        } else if (getX() > getBattleFieldWidth() - margin) {
            desiredHeading = -Math.PI / 2.0;
        } else if (getY() < margin) {
            desiredHeading = 0;
        } else if (getY() > getBattleFieldHeight() - margin) {
            desiredHeading = Math.PI;
        } else {
            double enemyBearing = Math.atan2(enemyX - getX(), enemyY - getY());
            desiredHeading = enemyBearing + direction * Math.PI / 2.0;

            double distance = Math.hypot(enemyX - getX(), enemyY - getY());
            if (distance < 190) {
                desiredHeading -= direction * 0.12;
            }
        }

        setTurnRightRadians(normalize(desiredHeading - getHeadingRadians()));
        setMaxVelocity(getEnergy() < 1.2 ? 5.0 : 8.0);
        setAhead(direction * 150);

        if (oldDirection != direction) {
            lastChangeTick = now;
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent event) {
        try {
            direction = -direction;
            lastChangeTick = getTime();
            setBack(140);
            setTurnRadarRight(50);
        } catch (RuntimeException ignored) {
            // Isolate collision callbacks from the main control loop.
        }
    }

    @Override
    public void onHitRobot(HitRobotEvent event) {
        try {
            direction = -direction;
            setBack(120);
            if (getGunHeat() == 0.0 && getEnergy() > 2.0) {
                setFire(2.0);
            }
        } catch (RuntimeException ignored) {
            // Isolate collision callbacks from the main control loop.
        }
    }

    @Override
    public void onHitWall(HitWallEvent event) {
        try {
            direction = -direction;
            setBack(160);
        } catch (RuntimeException ignored) {
            // Isolate wall callbacks from the main control loop.
        }
    }

    private double normalize(double angle) {
        while (angle > Math.PI) {
            angle -= 2.0 * Math.PI;
        }
        while (angle < -Math.PI) {
            angle += 2.0 * Math.PI;
        }
        return angle;
    }

    private double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }
}
