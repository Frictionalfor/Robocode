package army.boss;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.HudPainter;
import army.core.RadarUtils;
import robocode.HitByBulletEvent;
import robocode.HitRobotEvent;
import robocode.Rules;
import robocode.ScannedRobotEvent;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 3-Phase 1v5 Raid Boss ("Big Bull"):
 * - Phase 1 (KITE): Obsidian & Gold — perimeter anti-encirclement kiting + Virtual Guns.
 * - Phase 2 (CURTAIN, energy < 42): Amber & Orange — rapid 3-ray suppression bursts to regain energy.
 * - Phase 3 (ENRAGE, <= 2 foes left): Crimson & Red — aggressive close-range 3.0-power execution.
 */
public class BigBull extends ArmyBotBase {
    private static final int PHASE_KITE = 1;
    private static final int PHASE_CURTAIN = 2;
    private static final int PHASE_ENRAGE = 3;

    private final List<IncomingWave> waves = new ArrayList<>();
    private String lockedTargetName;
    private long lastFlipTime = -100;
    private int currentPhase = PHASE_KITE;
    private int curtainStep = 0;

    private static final class IncomingWave {
        final double fireX;
        final double fireY;
        final double speed;
        final long fireTime;

        IncomingWave(double fireX, double fireY, double speed, long fireTime) {
            this.fireX = fireX;
            this.fireY = fireY;
            this.speed = speed;
            this.fireTime = fireTime;
        }

        double radiusAt(long time) {
            return (time - fireTime) * speed;
        }
    }

    @Override
    protected void configureColors() {
        applyPhaseColors(PHASE_KITE);
    }

    private void applyPhaseColors(int phase) {
        if (phase == PHASE_ENRAGE) {
            applyFactionColors(new Color(145, 10, 15), Color.RED, Color.YELLOW, new Color(255, 30, 30));
        } else if (phase == PHASE_CURTAIN) {
            applyFactionColors(new Color(180, 90, 0), Color.YELLOW, Color.ORANGE, Color.ORANGE);
        } else {
            applyFactionColors(new Color(18, 18, 22), new Color(255, 190, 0), Color.RED, new Color(255, 70, 0));
        }
    }

    private int computePhase() {
        if (getOthers() <= 2) {
            return PHASE_ENRAGE;
        }
        if (getEnergy() < 42.0) {
            return PHASE_CURTAIN;
        }
        return PHASE_KITE;
    }

    @Override
    public void run() {
        initArmyBot();
        setMaxVelocity(8.0);
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            pruneWaves();
            int nextPhase = computePhase();
            if (nextPhase != currentPhase) {
                currentPhase = nextPhase;
                applyPhaseColors(currentPhase);
            }

            EnemySnapshot target = selectBossTarget();
            navigateBoss(target);

            if (target != null) {
                firePhaseWeapon(target);
            }

            updateRadar(target);
            execute();
        }
    }

    private EnemySnapshot selectBossTarget() {
        if (lockedTargetName != null) {
            EnemySnapshot locked = getEnemy(lockedTargetName);
            if (locked != null && locked.alive && !locked.teammate) {
                EnemySnapshot closest = selectClosestHostile();
                if (closest != null && !closest.name.equals(locked.name)
                        && closest.distance < 150.0 && locked.energy > 35.0) {
                    lockedTargetName = closest.name;
                    return closest;
                }
                return locked;
            }
            lockedTargetName = null;
        }

        EnemySnapshot best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (EnemySnapshot e : getAllEnemies()) {
            if (!e.alive || e.teammate) {
                continue;
            }
            double dist = GeoMath.distance(getX(), getY(), e.x, e.y);
            double score = dist * 0.85 + e.energy * 5.0;
            if (dist < 240.0) {
                score -= 130.0;
            }
            if (e.energy < 40.0) {
                score -= 180.0;
            }
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        if (best != null) {
            lockedTargetName = best.name;
        }
        return best;
    }

    private double chooseBossPower(EnemySnapshot target) {
        double power;
        if (currentPhase == PHASE_ENRAGE) {
            power = target.distance < 280.0 ? 3.0 : 2.3;
        } else if (currentPhase == PHASE_CURTAIN) {
            power = target.distance < 200.0 ? 2.2 : 1.3;
        } else {
            power = target.distance < 190.0 ? 3.0 : (target.distance < 380.0 ? 2.0 : 1.4);
        }
        if (getEnergy() < 16.0) {
            power = Math.min(power, 1.1);
        }
        if (getEnergy() < 7.0) {
            power = Math.min(power, 0.5);
        }
        double killPower = (target.energy + 0.15) / 4.0;
        if (target.energy < 14.0 && killPower < power) {
            power = Math.max(0.2, killPower);
        }
        return GeoMath.clamp(power, 0.1, Math.min(3.0, Math.max(0.1, getEnergy() - 0.1)));
    }

    private void firePhaseWeapon(EnemySnapshot target) {
        double power = chooseBossPower(target);
        double aimAngle = virtualGuns.selectBestAim(
                getX(), getY(), target, power,
                getTime(), getBattleFieldWidth(), getBattleFieldHeight(), true);

        if (currentPhase == PHASE_CURTAIN) {
            double[] fan = new double[]{-0.06, 0.0, 0.06};
            aimAngle = Utils.normalAbsoluteAngle(aimAngle + fan[curtainStep % fan.length]);
            curtainStep++;
        }

        hudTarget = target;
        hudAimAngle = aimAngle;
        hudBlockedByAlly = false;

        setTurnGunRightRadians(Utils.normalRelativeAngle(aimAngle - getGunHeadingRadians()));
        double tol = (currentPhase == PHASE_ENRAGE || target.distance < 190.0) ? 0.10 : 0.055;
        if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) <= tol
                && getEnergy() > power + 0.05) {
            setFire(power);
        }
    }

    private void navigateBoss(EnemySnapshot primary) {
        double fieldW = getBattleFieldWidth();
        double fieldH = getBattleFieldHeight();

        double cx = 0.0;
        double cy = 0.0;
        int count = 0;
        for (EnemySnapshot e : getAllEnemies()) {
            if (e.alive && !e.teammate) {
                cx += e.x;
                cy += e.y;
                count++;
            }
        }
        if (count > 0) {
            cx /= count;
            cy /= count;
        }

        if ((getTime() - lastFlipTime) >= 75L && Math.random() < 0.03) {
            moveOrientation = -moveOrientation;
            lastFlipTime = getTime();
        }

        double desiredAngle;
        if (count > 1 && currentPhase != PHASE_ENRAGE) {
            double fromCentroid = GeoMath.angleBetween(cx, cy, getX(), getY());
            double distCentroid = GeoMath.distance(cx, cy, getX(), getY());
            double desiredStandoff = (currentPhase == PHASE_CURTAIN) ? 340.0 : 300.0;
            double outwardBias = GeoMath.clamp((desiredStandoff - distCentroid) / 240.0, -0.35, 0.65);
            double orbitAngle = fromCentroid + moveOrientation * (Math.PI / 2.0 - outwardBias);

            double antiGrav = GeoMath.computeAntiGravityAngle(
                    getX(), getY(), fieldW, fieldH, getAllEnemies(), 5000.0, 24000.0);
            desiredAngle = Math.atan2(
                    Math.sin(orbitAngle) * 0.70 + Math.sin(antiGrav) * 0.30,
                    Math.cos(orbitAngle) * 0.70 + Math.cos(antiGrav) * 0.30);
        } else if (primary != null) {
            double bearing = GeoMath.angleBetween(getX(), getY(), primary.x, primary.y);
            double targetRange = (currentPhase == PHASE_ENRAGE) ? 165.0 : 260.0;
            double distAdjust = GeoMath.clamp((primary.distance - targetRange) / 260.0, -0.45, 0.60);
            desiredAngle = bearing + moveOrientation * (Math.PI / 2.0 - distAdjust);
        } else {
            desiredAngle = GeoMath.angleBetween(getX(), getY(), fieldW / 2.0, fieldH / 2.0);
        }

        GeoMath.moveSmoothToward(this, desiredAngle, moveOrientation, 155.0, 26.0, 120.0);
    }

    private void pruneWaves() {
        Iterator<IncomingWave> it = waves.iterator();
        while (it.hasNext()) {
            IncomingWave w = it.next();
            double maxDist = GeoMath.distance(getX(), getY(), w.fireX, w.fireY) + 90.0;
            if (w.radiusAt(getTime()) > maxDist) {
                it.remove();
            }
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        super.onScannedRobot(e);
        EnemySnapshot snap = getEnemy(e.getName());
        if (snap == null || snap.teammate) {
            return;
        }
        double drop = snap.detectBulletEnergyDrop();
        if (drop > 0.0) {
            waves.add(new IncomingWave(snap.x, snap.y, Rules.getBulletSpeed(drop), getTime() - 1L));
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        // Maintain forward momentum across phases rather than reversing into trailing crossfire
    }

    @Override
    public void onHitRobot(HitRobotEvent e) {
        super.onHitRobot(e);
        if (!isAlly(e.getName())) {
            double absAngle = getHeadingRadians() + e.getBearingRadians();
            setTurnGunRightRadians(Utils.normalRelativeAngle(absAngle - getGunHeadingRadians()));
            if (getGunHeat() == 0.0 && getEnergy() > 3.5) {
                setFire(3.0);
            }
        }
    }

    @Override
    public void onPaint(Graphics2D g) {
        String label = currentPhase == PHASE_ENRAGE ? "PHASE 3: ENRAGE"
                : currentPhase == PHASE_CURTAIN ? "PHASE 2: CURTAIN" : "PHASE 1: KITE";
        Color aura = currentPhase == PHASE_ENRAGE ? Color.RED
                : currentPhase == PHASE_CURTAIN ? Color.ORANGE : new Color(255, 190, 0);
        HudPainter.drawBossHud(g, getX(), getY(), currentPhase, label, aura);

        g.setColor(new Color(255, 80, 80, 110));
        for (IncomingWave w : waves) {
            int r = (int) w.radiusAt(getTime());
            g.drawOval((int) (w.fireX - r), (int) (w.fireY - r), r * 2, r * 2);
        }
        drawTargetLine(g, selectBossTarget(), aura);
    }
}
