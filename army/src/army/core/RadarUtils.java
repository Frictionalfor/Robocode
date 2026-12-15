package army.core;

import robocode.AdvancedRobot;
import robocode.util.Utils;

/**
 * Radar control helpers for 1v1 infinite-lock tracking and multi-bot melee sweeping.
 */
public final class RadarUtils {
    private RadarUtils() {
    }

    /**
     * Maintains a narrow-beam radar lock onto an enemy at {@code absBearingRad}.
     */
    public static void lockOnTarget(AdvancedRobot bot, double absBearingRad) {
        double radarTurn = Utils.normalRelativeAngle(absBearingRad - bot.getRadarHeadingRadians());
        double extraTurn = Math.copySign(Math.min(Math.PI / 8.0, Math.abs(radarTurn) * 0.5), radarTurn);
        bot.setTurnRadarRightRadians(radarTurn + extraTurn);
    }

    /**
     * Sweeps the radar continuously in 360 degrees for multi-opponent melee awareness.
     */
    public static void continuousMeleeSweep(AdvancedRobot bot) {
        bot.setTurnRadarRightRadians(Double.POSITIVE_INFINITY);
    }
}
