package army.duel;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Anti-Gravity force-field specialist with dynamic Virtual-Gun switching (Head-On, Linear, Circular)
 * and transient bullet-impact danger nodes that steer it out of enemy firing lanes.
 */
public class AntiGravityHawk extends ArmyBotBase {
    private final List<HazardNode> hazards = new ArrayList<>();

    private static final class HazardNode {
        final double x;
        final double y;
        final long expiryTime;

        HazardNode(double x, double y, long expiryTime) {
            this.x = x;
            this.y = y;
            this.expiryTime = expiryTime;
        }
    }

    @Override
    protected void configureColors() {
        setBodyColor(new Color(0, 150, 80));
        setGunColor(Color.CYAN);
        setRadarColor(Color.WHITE);
        setBulletColor(Color.GREEN);
        setScanColor(Color.CYAN);
    }

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            pruneHazards();
            EnemySnapshot target = selectTacticalHostile();
            double moveAngle = computeForceFieldAngle(target);

            if (target != null) {
                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.06, true);
            }

            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 150.0, 25.0, 110.0);
            updateRadar(target);
            execute();
        }
    }

    private double computeForceFieldAngle(EnemySnapshot target) {
        double fx = 0.0;
        double fy = 0.0;
        double fieldW = getBattleFieldWidth();
        double fieldH = getBattleFieldHeight();

        // Enemy repulsion
        for (EnemySnapshot e : getAllEnemies()) {
            if (!e.alive || e.teammate) {
                continue;
            }
            double dx = getX() - e.x;
            double dy = getY() - e.y;
            double distSq = Math.max(500.0, dx * dx + dy * dy);
            double dist = Math.sqrt(distSq);
            double weight = (getOthers() <= 1) ? 14000.0 : 22000.0;
            fx += (dx / dist) * (weight / distSq);
            fy += (dy / dist) * (weight / distSq);
        }

        // Transient bullet-hit hazard repulsion
        for (HazardNode h : hazards) {
            double dx = getX() - h.x;
            double dy = getY() - h.y;
            double distSq = Math.max(400.0, dx * dx + dy * dy);
            double dist = Math.sqrt(distSq);
            fx += (dx / dist) * (12000.0 / distSq);
            fy += (dy / dist) * (12000.0 / distSq);
        }

        // Wall repulsion
        double wallW = 4500.0;
        fx += wallW / Math.pow(Math.max(24.0, getX()), 2);
        fx -= wallW / Math.pow(Math.max(24.0, fieldW - getX()), 2);
        fy += wallW / Math.pow(Math.max(24.0, getY()), 2);
        fy -= wallW / Math.pow(Math.max(24.0, fieldH - getY()), 2);

        // Tangential swirl around primary target so we never stall on equilibrium points
        if (target != null) {
            double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
            double swirlAngle = bearing + moveOrientation * (Math.PI / 2.0);
            fx += Math.sin(swirlAngle) * 0.06;
            fy += Math.cos(swirlAngle) * 0.06;
        }

        return Math.atan2(fx, fy);
    }

    private void pruneHazards() {
        Iterator<HazardNode> it = hazards.iterator();
        while (it.hasNext()) {
            if (getTime() > it.next().expiryTime) {
                it.remove();
            }
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        hazards.add(new HazardNode(getX(), getY(), getTime() + 40L));
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        g.setColor(Color.RED);
        for (HazardNode h : hazards) {
            g.drawOval((int) h.x - 14, (int) h.y - 14, 28, 28);
        }
        drawTargetLine(g, selectTacticalHostile(), Color.CYAN);
    }
}
