package army.core;

import robocode.AdvancedRobot;
import robocode.util.Utils;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/**
 * Geometry, coordinate-projection, wall-smoothing, and drive helpers
 * using Classic Robocode's clockwise-from-North (+Y = 0 rad) convention.
 */
public final class GeoMath {
    private GeoMath() {
    }

    /**
     * Projects a point from (x, y) by {@code distance} along Robocode angle {@code angleRad}.
     */
    public static Point2D.Double project(double x, double y, double angleRad, double distance) {
        return new Point2D.Double(
                x + Math.sin(angleRad) * distance,
                y + Math.cos(angleRad) * distance
        );
    }

    /**
     * Returns the absolute Robocode angle (0 = North, PI/2 = East) from (x1, y1) to (x2, y2).
     */
    public static double angleBetween(double x1, double y1, double x2, double y2) {
        return Math.atan2(x2 - x1, y2 - y1);
    }

    /**
     * Returns Euclidean distance between (x1, y1) and (x2, y2).
     */
    public static double distance(double x1, double y1, double x2, double y2) {
        return Math.hypot(x2 - x1, y2 - y1);
    }

    /**
     * Clamps {@code value} into [{@code min}, {@code max}].
     */
    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /**
     * Clamps a point inside the battlefield with the specified wall margin.
     */
    public static Point2D.Double clampToField(
            double x, double y, double margin, double fieldWidth, double fieldHeight) {
        return new Point2D.Double(
                clamp(x, margin, Math.max(margin, fieldWidth - margin)),
                clamp(y, margin, Math.max(margin, fieldHeight - margin))
        );
    }

    /**
     * Smooths a desired travel angle away from battlefield walls using a look-ahead feeler stick.
     *
     * @param x            current robot X
     * @param y            current robot Y
     * @param desiredAngle desired absolute travel angle (radians)
     * @param orientation  +1 to rotate clockwise, -1 to rotate counter-clockwise around corners
     * @param wallStick    look-ahead distance in pixels (typically 120-160)
     * @param margin       safe margin from battlefield walls (typically 18-30)
     * @param fieldWidth   battlefield width
     * @param fieldHeight  battlefield height
     * @return adjusted travel angle that avoids wall collisions
     */
    public static double wallSmooth(
            double x, double y, double desiredAngle, int orientation,
            double wallStick, double margin, double fieldWidth, double fieldHeight) {
        Rectangle2D.Double safeBox = new Rectangle2D.Double(
                margin, margin,
                Math.max(10.0, fieldWidth - 2.0 * margin),
                Math.max(10.0, fieldHeight - 2.0 * margin)
        );
        double angle = desiredAngle;
        int steps = 0;
        while (!safeBox.contains(x + Math.sin(angle) * wallStick, y + Math.cos(angle) * wallStick)
                && steps < 120) {
            angle += orientation * 0.05;
            steps++;
        }
        return Utils.normalAbsoluteAngle(angle);
    }

    /**
     * Commands {@code bot} to move toward {@code targetAngleRad} using whichever of forward or
     * reverse requires less than 90 degrees of turning ("Back-As-Front" optimization).
     *
     * @param bot            the AdvancedRobot to steer
     * @param targetAngleRad desired absolute movement direction (radians)
     * @param distance       desired travel magnitude (positive)
     */
    public static void setBackAsFront(AdvancedRobot bot, double targetAngleRad, double distance) {
        double turn = Utils.normalRelativeAngle(targetAngleRad - bot.getHeadingRadians());
        if (Math.abs(turn) > Math.PI / 2.0) {
            double backTurn = Utils.normalRelativeAngle(turn + Math.PI);
            bot.setTurnRightRadians(backTurn);
            bot.setBack(distance);
        } else {
            bot.setTurnRightRadians(turn);
            bot.setAhead(distance);
        }
    }

    /**
     * Convenience wrapper that applies {@link #wallSmooth} and {@link #setBackAsFront} in one call.
     */
    public static void moveSmoothToward(
            AdvancedRobot bot, double desiredAngleRad, int orientation,
            double wallStick, double margin, double distance) {
        double smoothed = wallSmooth(
                bot.getX(), bot.getY(), desiredAngleRad, orientation,
                wallStick, margin, bot.getBattleFieldWidth(), bot.getBattleFieldHeight()
        );
        setBackAsFront(bot, smoothed, distance);
    }

    /**
     * Returns true if point (px, py) lies within {@code clearance} pixels of the line segment
     * starting at (ox, oy) along {@code rayAngleRad} up to {@code maxRange}.
     */
    public static boolean isPointNearRay(
            double ox, double oy, double rayAngleRad, double maxRange,
            double px, double py, double clearance) {
        double dx = px - ox;
        double dy = py - oy;
        double ux = Math.sin(rayAngleRad);
        double uy = Math.cos(rayAngleRad);
        double along = dx * ux + dy * uy;
        if (along <= 0.0 || along >= maxRange) {
            return false;
        }
        double perp = Math.abs(dx * uy - dy * ux);
        return perp <= clearance;
    }

    /**
     * Computes a classic melee anti-gravity destination vector by summing inverse-square repulsion
     * from all active enemies and wall boundaries, then steers the robot along the net force.
     */
    public static double computeAntiGravityAngle(
            double myX, double myY, double fieldW, double fieldH,
            Iterable<EnemySnapshot> enemies, double wallWeight, double enemyWeight) {
        double fx = 0.0;
        double fy = 0.0;

        for (EnemySnapshot e : enemies) {
            if (!e.alive) {
                continue;
            }
            double dx = myX - e.x;
            double dy = myY - e.y;
            double distSq = Math.max(400.0, dx * dx + dy * dy);
            double force = enemyWeight / distSq;
            double dist = Math.sqrt(distSq);
            fx += (dx / dist) * force;
            fy += (dy / dist) * force;
        }

        // Wall repulsion so bots don't pin themselves in corners
        fx += wallWeight / Math.pow(Math.max(20.0, myX), 2);
        fx -= wallWeight / Math.pow(Math.max(20.0, fieldW - myX), 2);
        fy += wallWeight / Math.pow(Math.max(20.0, myY), 2);
        fy -= wallWeight / Math.pow(Math.max(20.0, fieldH - myY), 2);

        if (Math.abs(fx) < 1e-9 && Math.abs(fy) < 1e-9) {
            return angleBetween(myX, myY, fieldW / 2.0, fieldH / 2.0);
        }
        return Math.atan2(fx, fy);
    }
}
