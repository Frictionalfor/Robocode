package ag.robo;

import robocode.AdvancedRobot;
import robocode.Rules;
import robocode.util.Utils;

/**
 * 1v1 width-lock radar with automatic re-acquisition sweep if scan data goes stale.
 */
public final class RadarController {

    private int sweepDirection = 1;

    public void reset() {
        sweepDirection = 1;
    }

    public void update(AdvancedRobot bot, EnemyTracker enemy) {
        long time = bot.getTime();
        if (!enemy.hasTarget() || (time - enemy.getLastScanTime()) > 2) {
            bot.setTurnRadarRightRadians(sweepDirection * Rules.RADAR_TURN_RATE_RADIANS);
            return;
        }

        double absBearing = GeoUtils.absBearing(bot.getX(), bot.getY(), enemy.getX(), enemy.getY());
        double radarTurn = Utils.normalRelativeAngle(absBearing - bot.getRadarHeadingRadians());
        double extraTurn = Math.min(Math.atan(36.0 / Math.max(40.0, enemy.getDistance())),
                Rules.RADAR_TURN_RATE_RADIANS * 0.5);
        if (radarTurn < 0) {
            radarTurn -= extraTurn;
            sweepDirection = -1;
        } else {
            radarTurn += extraTurn;
            sweepDirection = 1;
        }
        bot.setTurnRadarRightRadians(radarTurn);
    }
}
