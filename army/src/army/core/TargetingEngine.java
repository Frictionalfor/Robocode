package army.core;

import robocode.Rules;
import robocode.util.Utils;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Predictive firing algorithms (Head-On, Linear, Circular) and a Virtual-Gun selector
 * that tracks live hit accuracy per gun model against the current opponent.
 */
public final class TargetingEngine {
    private static final double WALL_MARGIN = 18.0;

    private TargetingEngine() {
    }

    /**
     * Direct line-of-sight aim angle.
     */
    public static double headOnAim(double myX, double myY, double enemyX, double enemyY) {
        return GeoMath.angleBetween(myX, myY, enemyX, enemyY);
    }

    /**
     * Iterative linear predictive aim assuming constant enemy heading and velocity.
     */
    public static double linearAim(
            double myX, double myY, EnemySnapshot e, double bulletPower,
            double fieldW, double fieldH) {
        double bulletSpeed = Rules.getBulletSpeed(GeoMath.clamp(bulletPower, 0.1, 3.0));
        double predX = e.x;
        double predY = e.y;
        double t = GeoMath.distance(myX, myY, predX, predY) / bulletSpeed;

        for (int i = 0; i < 6; i++) {
            predX = e.x + Math.sin(e.heading) * e.velocity * t;
            predY = e.y + Math.cos(e.heading) * e.velocity * t;
            Point2D.Double clamped = GeoMath.clampToField(predX, predY, WALL_MARGIN, fieldW, fieldH);
            predX = clamped.x;
            predY = clamped.y;
            t = GeoMath.distance(myX, myY, predX, predY) / bulletSpeed;
        }
        return GeoMath.angleBetween(myX, myY, predX, predY);
    }

    /**
     * Iterative circular predictive aim integrating enemy turn rate {@code deltaHeading} per tick.
     */
    public static double circularAim(
            double myX, double myY, EnemySnapshot e, double bulletPower,
            double fieldW, double fieldH) {
        double bulletSpeed = Rules.getBulletSpeed(GeoMath.clamp(bulletPower, 0.1, 3.0));
        double deltaTime = 0.0;
        double predX = e.x;
        double predY = e.y;
        double predHeading = e.heading;
        double turnRate = GeoMath.clamp(e.deltaHeading, -Rules.MAX_TURN_RATE_RADIANS, Rules.MAX_TURN_RATE_RADIANS);

        while ((++deltaTime) * bulletSpeed < GeoMath.distance(myX, myY, predX, predY) && deltaTime < 120.0) {
            predX += Math.sin(predHeading) * e.velocity;
            predY += Math.cos(predHeading) * e.velocity;
            predHeading += turnRate;
            if (predX < WALL_MARGIN || predY < WALL_MARGIN
                    || predX > fieldW - WALL_MARGIN || predY > fieldH - WALL_MARGIN) {
                Point2D.Double clamped = GeoMath.clampToField(predX, predY, WALL_MARGIN, fieldW, fieldH);
                predX = clamped.x;
                predY = clamped.y;
                break;
            }
        }
        return GeoMath.angleBetween(myX, myY, predX, predY);
    }

    /**
     * Selects smart bullet power based on distance and remaining robot energy.
     */
    public static double chooseBulletPower(double distance, double myEnergy, double enemyEnergy) {
        double power;
        if (distance < 150.0) {
            power = 3.0;
        } else if (distance < 350.0) {
            power = 2.2;
        } else if (distance < 550.0) {
            power = 1.4;
        } else {
            power = 0.8;
        }
        if (myEnergy < 20.0) {
            power = Math.min(power, 1.0);
        }
        if (myEnergy < 8.0) {
            power = Math.min(power, 0.4);
        }
        // Don't overkill a nearly dead enemy
        double minKillPower = (enemyEnergy + 0.1) / 4.0;
        if (enemyEnergy < 12.0 && minKillPower < power) {
            power = Math.max(0.1, minKillPower);
        }
        return GeoMath.clamp(power, 0.1, Math.min(3.0, Math.max(0.1, myEnergy - 0.1)));
    }

    /**
     * Tracks virtual bullets across Head-On, Linear, and Circular aiming algorithms and returns
     * the firing angle from whichever gun currently has the highest hit score.
     */
    public static class VirtualGunSuite {
        public static final int HEAD_ON = 0;
        public static final int LINEAR = 1;
        public static final int CIRCULAR = 2;

        private static final double HIT_RADIUS = 20.0;
        private final double[] hits = new double[3];
        private final double[] shots = new double[3];
        private final List<VirtualBullet> active = new ArrayList<>();

        private static final class VirtualBullet {
            final int gunIndex;
            final String targetName;
            final double originX;
            final double originY;
            final double angle;
            final double speed;
            final long fireTime;

            VirtualBullet(int gunIndex, String targetName, double originX, double originY,
                          double angle, double speed, long fireTime) {
                this.gunIndex = gunIndex;
                this.targetName = targetName;
                this.originX = originX;
                this.originY = originY;
                this.angle = angle;
                this.speed = speed;
                this.fireTime = fireTime;
            }
        }

        /**
         * Updates all active virtual bullets against the scanned enemy position.
         */
        public void update(EnemySnapshot e, long currentTime, double fieldW, double fieldH) {
            Iterator<VirtualBullet> it = active.iterator();
            while (it.hasNext()) {
                VirtualBullet vb = it.next();
                if (!vb.targetName.equals(e.name)) {
                    if (currentTime - vb.fireTime > 120L) {
                        it.remove();
                    }
                    continue;
                }
                double traveled = (currentTime - vb.fireTime) * vb.speed;
                double bx = vb.originX + Math.sin(vb.angle) * traveled;
                double by = vb.originY + Math.cos(vb.angle) * traveled;

                if (GeoMath.distance(bx, by, e.x, e.y) <= HIT_RADIUS) {
                    hits[vb.gunIndex] += 1.0;
                    it.remove();
                } else if (bx < 0 || by < 0 || bx > fieldW || by > fieldH
                        || traveled > GeoMath.distance(vb.originX, vb.originY, e.x, e.y) + 60.0) {
                    it.remove();
                }
            }
        }

        /**
         * Fires virtual bullets for all three gun models and returns the best gun's angle.
         */
        public double selectBestAim(
                double myX, double myY, EnemySnapshot e, double bulletPower,
                long currentTime, double fieldW, double fieldH, boolean spawnVirtualBullets) {
            double speed = Rules.getBulletSpeed(GeoMath.clamp(bulletPower, 0.1, 3.0));
            double[] angles = new double[]{
                    headOnAim(myX, myY, e.x, e.y),
                    linearAim(myX, myY, e, bulletPower, fieldW, fieldH),
                    circularAim(myX, myY, e, bulletPower, fieldW, fieldH)
            };

            if (spawnVirtualBullets) {
                for (int i = 0; i < 3; i++) {
                    shots[i] += 1.0;
                    active.add(new VirtualBullet(i, e.name, myX, myY, angles[i], speed, currentTime));
                }
            }

            int best = CIRCULAR;
            double bestScore = -1.0;
            for (int i = 0; i < 3; i++) {
                // Slight prior toward circular/linear on cold start
                double rate = (hits[i] + (i == CIRCULAR ? 0.15 : i == LINEAR ? 0.1 : 0.0))
                        / (shots[i] + 5.0);
                if (rate > bestScore) {
                    bestScore = rate;
                    best = i;
                }
            }
            return Utils.normalAbsoluteAngle(angles[best]);
        }

        public int getBestGunIndex() {
            int best = CIRCULAR;
            double bestScore = -1.0;
            for (int i = 0; i < 3; i++) {
                double rate = hits[i] / Math.max(1.0, shots[i]);
                if (rate > bestScore) {
                    bestScore = rate;
                    best = i;
                }
            }
            return best;
        }
    }
}
