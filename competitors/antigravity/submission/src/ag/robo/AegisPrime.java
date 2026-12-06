package ag.robo;

import robocode.AdvancedRobot;
import robocode.BulletHitBulletEvent;
import robocode.BulletHitEvent;
import robocode.HitByBulletEvent;
import robocode.HitRobotEvent;
import robocode.RobotStatus;
import robocode.ScannedRobotEvent;
import robocode.StatusEvent;

import java.awt.Color;

/**
 * AegisPrime - Google Antigravity (AGY) Season 1 Robocode Classic entry.
 */
public class AegisPrime extends AdvancedRobot {

    private final EnemyTracker enemy = new EnemyTracker();
    private final RadarController radar = new RadarController();
    private final WaveSurfer surfer = new WaveSurfer();
    private final VirtualGunSystem guns = new VirtualGunSystem();

    @Override
    public void run() {
        try {
            setColors(new Color(18, 36, 82), new Color(215, 175, 45), new Color(75, 200, 255));
            setAdjustGunForRobotTurn(true);
            setAdjustRadarForGunTurn(true);

            enemy.resetRound();
            radar.reset();
            surfer.resetRound();
            guns.resetRound();
        } catch (RuntimeException ignored) {
        }

        while (true) {
            try {
                radar.update(this, enemy);
                surfer.update(this, enemy);
                guns.updateAndFire(this, enemy);
            } catch (RuntimeException ignored) {
            }
            execute();
        }
    }

    @Override
    public void onStatus(StatusEvent e) {
        try {
            RobotStatus s = e.getStatus();
            enemy.recordMyState(s.getTime(), s.getX(), s.getY(), s.getHeadingRadians(), s.getVelocity());
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        try {
            EnemyTracker.EnemyFireEvent fireEvent = enemy.onScanned(
                    getTime(), getX(), getY(), getHeadingRadians(), e);
            if (fireEvent != null) {
                surfer.addWave(fireEvent);
            }
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        try {
            enemy.onHitByBullet(e);
            surfer.recordBulletHit(enemy.getName(), getTime(), e.getBullet());
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    public void onBulletHitBullet(BulletHitBulletEvent e) {
        try {
            surfer.recordBulletHit(enemy.getName(), getTime(), e.getHitBullet());
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    public void onBulletHit(BulletHitEvent e) {
        try {
            enemy.onOurBulletHit(e);
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    public void onHitRobot(HitRobotEvent e) {
        try {
            enemy.onHitRobot(e);
        } catch (RuntimeException ignored) {
        }
    }
}
