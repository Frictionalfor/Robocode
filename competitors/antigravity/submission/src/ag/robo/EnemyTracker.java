package ag.robo;

import robocode.BulletHitEvent;
import robocode.HitByBulletEvent;
import robocode.HitRobotEvent;
import robocode.Rules;
import robocode.ScannedRobotEvent;
import robocode.util.Utils;

/**
 * Tracks opponent kinematics, rammer tendency, and compensated bullet-fire energy drops.
 */
public final class EnemyTracker {

    public static final class EnemyFireEvent {
        public final double fireX;
        public final double fireY;
        public final long fireTime;
        public final double bulletPower;
        public final double bulletSpeed;
        public final double directAngle;
        public final int surfDirection;

        public EnemyFireEvent(double fireX, double fireY, long fireTime,
                              double bulletPower, double directAngle, int surfDirection) {
            this.fireX = fireX;
            this.fireY = fireY;
            this.fireTime = fireTime;
            this.bulletPower = bulletPower;
            this.bulletSpeed = Rules.getBulletSpeed(bulletPower);
            this.directAngle = directAngle;
            this.surfDirection = surfDirection;
        }
    }

    private String name;
    private boolean hasTarget;
    private long lastScanTime = -100;

    private double x;
    private double y;
    private double prevX;
    private double prevY;
    private double heading;
    private double prevHeading;
    private double turnRate;
    private double velocity;
    private double prevVelocity;
    private double distance = 400.0;
    private double absBearing;
    private double energy = 100.0;
    private double prevEnergy = 100.0;

    private double expectedEnemyDamage;
    private double expectedEnemyHeal;
    private int ramEventsCount;
    private int totalScans;
    private int advancingScans;

    private static final int HISTORY_SIZE = 8;
    private final double[] myHistoryX = new double[HISTORY_SIZE];
    private final double[] myHistoryY = new double[HISTORY_SIZE];
    private final double[] myHistoryHeading = new double[HISTORY_SIZE];
    private final double[] myHistoryVelocity = new double[HISTORY_SIZE];
    private final long[] myHistoryTime = new long[HISTORY_SIZE];

    public void resetRound() {
        hasTarget = false;
        lastScanTime = -100;
        expectedEnemyDamage = 0;
        expectedEnemyHeal = 0;
        energy = 100.0;
        prevEnergy = 100.0;
        prevVelocity = 0;
        velocity = 0;
        turnRate = 0;
        for (int i = 0; i < HISTORY_SIZE; i++) {
            myHistoryTime[i] = -100;
        }
    }

    public void recordMyState(long time, double mx, double my, double mHeading, double mVelocity) {
        int idx = (int) (time % HISTORY_SIZE);
        if (idx < 0) idx += HISTORY_SIZE;
        myHistoryX[idx] = mx;
        myHistoryY[idx] = my;
        myHistoryHeading[idx] = mHeading;
        myHistoryVelocity[idx] = mVelocity;
        myHistoryTime[idx] = time;
    }

    public EnemyFireEvent onScanned(long time, double myX, double myY, double myHeading, ScannedRobotEvent e) {
        if (name == null || !name.equals(e.getName())) {
            name = e.getName();
            ramEventsCount = 0;
            totalScans = 0;
            advancingScans = 0;
        }

        long dt = hasTarget ? Math.max(1, time - lastScanTime) : 1;
        prevX = hasTarget ? x : myX;
        prevY = hasTarget ? y : myY;
        prevHeading = hasTarget ? heading : e.getHeadingRadians();
        prevVelocity = hasTarget ? velocity : e.getVelocity();
        prevEnergy = hasTarget ? energy : e.getEnergy();

        distance = e.getDistance();
        absBearing = Utils.normalAbsoluteAngle(myHeading + e.getBearingRadians());
        x = myX + Math.sin(absBearing) * distance;
        y = myY + Math.cos(absBearing) * distance;
        heading = e.getHeadingRadians();
        velocity = e.getVelocity();
        turnRate = Utils.normalRelativeAngle(heading - prevHeading) / dt;
        energy = e.getEnergy();

        totalScans++;
        double angleToMe = GeoUtils.absBearing(x, y, myX, myY);
        double advVel = velocity * Math.cos(heading - angleToMe);
        if (advVel > 4.0 && distance < 320.0) {
            advancingScans++;
        }

        EnemyFireEvent fired = null;
        if (hasTarget && dt <= 2) {
            double rawDrop = prevEnergy + expectedEnemyHeal - expectedEnemyDamage - energy;
            boolean likelyWallHit = Math.abs(prevVelocity) > 2.0
                    && Math.abs(velocity) < 0.1
                    && GeoUtils.minWallDistance(x, y) < 22.0;

            if (!likelyWallHit
                    && rawDrop >= Rules.MIN_BULLET_POWER - 0.01
                    && rawDrop <= Rules.MAX_BULLET_POWER + 0.01) {
                double power = GeoUtils.clamp(rawDrop, Rules.MIN_BULLET_POWER, Rules.MAX_BULLET_POWER);
                long fireTime = time - 1;
                int prevIdx = (int) (fireTime % HISTORY_SIZE);
                if (prevIdx < 0) prevIdx += HISTORY_SIZE;
                double refX = (myHistoryTime[prevIdx] == fireTime) ? myHistoryX[prevIdx] : myX;
                double refY = (myHistoryTime[prevIdx] == fireTime) ? myHistoryY[prevIdx] : myY;
                double refH = (myHistoryTime[prevIdx] == fireTime) ? myHistoryHeading[prevIdx] : myHeading;
                double refV = (myHistoryTime[prevIdx] == fireTime) ? myHistoryVelocity[prevIdx] : 0.0;

                double directAngle = GeoUtils.absBearing(prevX, prevY, refX, refY);
                double lateralVel = refV * Math.sin(refH - directAngle);
                int surfDir = (lateralVel >= 0) ? 1 : -1;
                fired = new EnemyFireEvent(prevX, prevY, fireTime, power, directAngle, surfDir);
            }
        }

        expectedEnemyDamage = 0;
        expectedEnemyHeal = 0;
        hasTarget = true;
        lastScanTime = time;
        return fired;
    }

    public void onOurBulletHit(BulletHitEvent e) {
        expectedEnemyDamage += Rules.getBulletDamage(e.getBullet().getPower());
    }

    public void onHitByBullet(HitByBulletEvent e) {
        expectedEnemyHeal += Rules.getBulletHitBonus(e.getBullet().getPower());
    }

    public void onHitRobot(HitRobotEvent e) {
        expectedEnemyDamage += Rules.ROBOT_HIT_DAMAGE;
        ramEventsCount++;
    }

    public boolean isLikelyRammer() {
        return ramEventsCount >= 2 || (totalScans > 40 && (double) advancingScans / totalScans > 0.45);
    }

    public boolean hasTarget() { return hasTarget; }
    public String getName() { return name; }
    public long getLastScanTime() { return lastScanTime; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getHeading() { return heading; }
    public double getTurnRate() { return turnRate; }
    public double getVelocity() { return velocity; }
    public double getPrevVelocity() { return prevVelocity; }
    public double getDistance() { return distance; }
    public double getAbsBearing() { return absBearing; }
    public double getEnergy() { return energy; }
}
