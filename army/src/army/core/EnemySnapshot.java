package army.core;

import robocode.ScannedRobotEvent;

/**
 * Tracks the latest kinematic state, energy history, and angular turn rate of an enemy tank.
 */
public class EnemySnapshot {
    public final String name;
    public double x;
    public double y;
    public double heading;
    public double prevHeading;
    public double deltaHeading;
    public double velocity;
    public double energy;
    public double prevEnergy;
    public double distance;
    public double bearing;
    public long lastSeenTime = -1L;
    public boolean alive = true;
    public boolean teammate = false;

    public EnemySnapshot(String name) {
        this.name = name;
        this.energy = 100.0;
        this.prevEnergy = 100.0;
    }

    /**
     * Updates state from a live {@link ScannedRobotEvent} relative to the observer's position.
     */
    public void updateFromScan(
            ScannedRobotEvent e, double myX, double myY, double myHeadingRad, boolean isTeammate) {
        long dt = Math.max(1L, e.getTime() - lastSeenTime);
        this.prevHeading = this.heading;
        this.prevEnergy = this.energy;

        double absBearing = myHeadingRad + e.getBearingRadians();
        this.x = myX + Math.sin(absBearing) * e.getDistance();
        this.y = myY + Math.cos(absBearing) * e.getDistance();
        this.heading = e.getHeadingRadians();
        this.deltaHeading = robocode.util.Utils.normalRelativeAngle(this.heading - this.prevHeading) / dt;
        this.velocity = e.getVelocity();
        this.energy = e.getEnergy();
        this.distance = e.getDistance();
        this.bearing = absBearing;
        this.lastSeenTime = e.getTime();
        this.alive = true;
        this.teammate = isTeammate;
    }

    /**
     * Updates state from a radio {@link SquadMessage} sent by a teammate.
     */
    public void updateFromSquadMessage(SquadMessage msg, double myX, double myY) {
        if (msg.time <= this.lastSeenTime && this.alive) {
            return;
        }
        long dt = Math.max(1L, msg.time - lastSeenTime);
        this.prevHeading = this.heading;
        this.prevEnergy = this.energy;
        this.x = msg.targetX;
        this.y = msg.targetY;
        this.heading = msg.targetHeading;
        this.deltaHeading = robocode.util.Utils.normalRelativeAngle(this.heading - this.prevHeading) / dt;
        this.velocity = msg.targetVelocity;
        this.energy = msg.targetEnergy;
        this.distance = GeoMath.distance(myX, myY, x, y);
        this.bearing = GeoMath.angleBetween(myX, myY, x, y);
        this.lastSeenTime = msg.time;
        this.alive = true;
    }

    /**
     * Returns positive energy drop since last observation if consistent with firing a bullet.
     */
    public double detectBulletEnergyDrop() {
        double drop = prevEnergy - energy;
        if (drop >= 0.099 && drop <= 3.001) {
            return drop;
        }
        return 0.0;
    }
}
