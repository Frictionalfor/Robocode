package ag.robo;

import robocode.Rules;
import robocode.util.Utils;

/**
 * Geometry, Robocode movement physics, and wall-smoothing helpers (North=0, clockwise radians).
 */
public final class GeoUtils {

    public static final double FIELD_WIDTH = 800.0;
    public static final double FIELD_HEIGHT = 600.0;
    public static final double ROBOT_HALF_SIZE = 18.0;
    public static final double WALL_MARGIN = 22.0;

    private GeoUtils() {
    }

    public static double absBearing(double x1, double y1, double x2, double y2) {
        return Math.atan2(x2 - x1, y2 - y1);
    }

    public static double distance(double x1, double y1, double x2, double y2) {
        return Math.hypot(x2 - x1, y2 - y1);
    }

    public static double clamp(double val, double min, double max) {
        return Math.max(min, Math.min(max, val));
    }

    public static double maxEscapeAngle(double bulletSpeed) {
        return Math.asin(clamp(Rules.MAX_VELOCITY / Math.max(1.0, bulletSpeed), 0.0, 1.0));
    }

    public static boolean inField(double x, double y, double margin) {
        return x >= margin && x <= FIELD_WIDTH - margin && y >= margin && y <= FIELD_HEIGHT - margin;
    }

    public static double clampX(double x, double margin) {
        return clamp(x, margin, FIELD_WIDTH - margin);
    }

    public static double clampY(double y, double margin) {
        return clamp(y, margin, FIELD_HEIGHT - margin);
    }

    public static double minWallDistance(double x, double y) {
        double dx = Math.min(x, FIELD_WIDTH - x);
        double dy = Math.min(y, FIELD_HEIGHT - y);
        return Math.min(dx, dy);
    }

    /**
     * Iterative stick-projection wall smoothing. Falls back toward field center if boxed in.
     */
    public static double wallSmooth(double x, double y, double desiredAngle, int orientation,
                                    double stickLength, double margin) {
        double angle = Utils.normalAbsoluteAngle(desiredAngle);
        int dir = (orientation >= 0) ? 1 : -1;
        for (int i = 0; i < 64; i++) {
            double testX = x + Math.sin(angle) * stickLength;
            double testY = y + Math.cos(angle) * stickLength;
            if (inField(testX, testY, margin)) {
                return angle;
            }
            angle = Utils.normalAbsoluteAngle(angle + dir * 0.08);
        }
        return absBearing(x, y, FIELD_WIDTH * 0.5, FIELD_HEIGHT * 0.5);
    }

    /**
     * Advances robot state [x, y, headingRad, velocity] by one Robocode tick.
     */
    public static void stepRobotPhysics(double[] state, double desiredAngle, double maxSpeed) {
        double heading = state[2];
        double velocity = state[3];

        double angleDiff = Utils.normalRelativeAngle(desiredAngle - heading);
        double moveDir = 1.0;
        if (Math.abs(angleDiff) > Math.PI * 0.5) {
            angleDiff = Utils.normalRelativeAngle(angleDiff + Math.PI);
            moveDir = -1.0;
        }

        double maxTurn = Rules.getTurnRateRadians(velocity);
        double actualTurn = clamp(angleDiff, -maxTurn, maxTurn);
        heading = Utils.normalAbsoluteAngle(heading + actualTurn);

        double targetVel = maxSpeed * moveDir;
        double nextVel;
        if (Math.abs(targetVel) < 0.01) {
            if (velocity > 0) {
                nextVel = Math.max(0.0, velocity - Rules.DECELERATION);
            } else {
                nextVel = Math.min(0.0, velocity + Rules.DECELERATION);
            }
        } else if (velocity * targetVel >= 0) {
            if (Math.abs(targetVel) >= Math.abs(velocity)) {
                nextVel = velocity + clamp(targetVel - velocity, -Rules.ACCELERATION, Rules.ACCELERATION);
            } else {
                nextVel = velocity + clamp(targetVel - velocity, -Rules.DECELERATION, Rules.DECELERATION);
            }
        } else {
            double step = (targetVel > velocity) ? Rules.DECELERATION : -Rules.DECELERATION;
            nextVel = velocity + step;
            if ((targetVel > 0 && nextVel > 0) || (targetVel < 0 && nextVel < 0)) {
                nextVel = clamp(nextVel, -Rules.ACCELERATION, Rules.ACCELERATION);
            }
        }
        nextVel = clamp(nextVel, -Rules.MAX_VELOCITY, Rules.MAX_VELOCITY);

        state[0] = clampX(state[0] + Math.sin(heading) * nextVel, ROBOT_HALF_SIZE);
        state[1] = clampY(state[1] + Math.cos(heading) * nextVel, ROBOT_HALF_SIZE);
        state[2] = heading;
        state[3] = nextVel;
    }
}
