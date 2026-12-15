package army.core;

import robocode.HitRobotEvent;
import robocode.MessageEvent;
import robocode.RobotDeathEvent;
import robocode.Rules;
import robocode.ScannedRobotEvent;
import robocode.TeamRobot;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;
import java.io.IOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared base class for team-capable army tanks. Works seamlessly in both solo Free-For-All
 * battles and coordinated Team battles via radio telemetry.
 */
public abstract class ArmyBotBase extends TeamRobot {
    protected final Map<String, EnemySnapshot> enemies = new LinkedHashMap<>();
    protected final TargetingEngine.VirtualGunSuite virtualGuns = new TargetingEngine.VirtualGunSuite();
    protected String priorityTargetName;
    protected long priorityExpiryTime;
    protected int moveOrientation = 1;
    protected EnemySnapshot hudTarget;
    protected double hudAimAngle;
    protected boolean hudBlockedByAlly;

    /**
     * Initializes independent gun/radar turning and delegates tank styling to subclasses.
     */
    protected void initArmyBot() {
        setAdjustGunForRobotTurn(true);
        setAdjustRadarForGunTurn(true);
        setAdjustRadarForRobotTurn(true);
        configureColors();
    }

    protected abstract void configureColors();

    protected void applyFactionColors(Color body, Color gun, Color radar, Color bullet) {
        setBodyColor(body);
        setGunColor(gun);
        setRadarColor(radar);
        setBulletColor(bullet);
        setScanColor(radar);
    }

    protected void updateRadar(EnemySnapshot primary) {
        if (getOthers() == 1 && primary != null && (getTime() - primary.lastSeenTime) <= 4) {
            double absBearing = GeoMath.angleBetween(getX(), getY(), primary.x, primary.y);
            RadarUtils.lockOnTarget(this, absBearing);
        } else {
            RadarUtils.continuousMeleeSweep(this);
        }
    }

    /**
     * Returns true if {@code name} belongs to our Robocode team or our color faction
     * ({@code army.teama.*} / {@code army.teamb.*}), so allies never attack each other even
     * if spawned individually outside a {@code .team} roster.
     */
    protected boolean isAlly(String name) {
        if (name == null) {
            return false;
        }
        if (isTeammate(name)) {
            return true;
        }
        String myName = getName();
        if (myName == null) {
            return false;
        }
        return (myName.startsWith("army.teama.") && name.startsWith("army.teama."))
                || (myName.startsWith("army.teamb.") && name.startsWith("army.teamb."))
                || (myName.startsWith("army.boss.HunterTrooper") && name.startsWith("army.boss.HunterTrooper"))
                || (myName.startsWith("army.formation.Phalanx") && name.startsWith("army.formation.Phalanx"))
                || (myName.startsWith("army.formation.Pincer") && name.startsWith("army.formation.Pincer"))
                || (myName.startsWith("army.vip.Vip") && name.startsWith("army.vip.Vip"))
                || (myName.startsWith("army.vip.Assassin") && name.startsWith("army.vip.Assassin"));
    }

    /**
     * Broadcasts an enemy snapshot to teammates when operating inside a team.
     */
    protected void broadcastEnemy(SquadMessage.Type type, EnemySnapshot e) {
        if (getTeammates() == null || e == null || e.teammate) {
            return;
        }
        try {
            broadcastMessage(new SquadMessage(
                    type, e.name, e.x, e.y, e.heading, e.velocity, e.energy, e.lastSeenTime));
        } catch (IOException ignored) {
        }
    }

    /**
     * Broadcasts this robot's live coordinates to teammates so allies never shoot across its path.
     */
    protected void broadcastAllyPos() {
        if (getTeammates() == null || (getTime() % 2L) != 0L) {
            return;
        }
        try {
            broadcastMessage(new SquadMessage(
                    SquadMessage.Type.ALLY_POS, getName(),
                    getX(), getY(), getHeadingRadians(), getVelocity(), getEnergy(), getTime()));
        } catch (IOException ignored) {
        }
    }

    /**
     * Returns true if any living ally lies near the bullet path toward {@code targetDist}.
     */
    protected boolean isFriendlyInLineOfFire(double aimAngle, double targetDist, double bulletPower) {
        double bulletSpeed = Rules.getBulletSpeed(GeoMath.clamp(bulletPower, 0.1, 3.0));
        double maxRange = targetDist + 24.0;
        for (EnemySnapshot ally : enemies.values()) {
            if (!ally.alive || !ally.teammate || (getTime() - ally.lastSeenTime) > 16L) {
                continue;
            }
            double distToAlly = GeoMath.distance(getX(), getY(), ally.x, ally.y);
            if (distToAlly >= maxRange) {
                continue;
            }
            if (GeoMath.isPointNearRay(getX(), getY(), aimAngle, maxRange, ally.x, ally.y, 52.0)) {
                return true;
            }
            double tImpact = distToAlly / bulletSpeed;
            for (double mult : new double[]{0.6, 1.0, 1.35}) {
                double predX = ally.x + Math.sin(ally.heading) * ally.velocity * (tImpact * mult);
                double predY = ally.y + Math.cos(ally.heading) * ally.velocity * (tImpact * mult);
                if (GeoMath.isPointNearRay(getX(), getY(), aimAngle, maxRange, predX, predY, 52.0)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Blends a gentle separation vector when a teammate is dangerously close (< 90 px)
     * so squadmates keep clear firing lanes and avoid ramming one another.
     */
    protected double applyAllySeparation(double desiredAngle) {
        double sx = 0.0;
        double sy = 0.0;
        boolean needSep = false;
        for (EnemySnapshot ally : enemies.values()) {
            if (!ally.alive || !ally.teammate || (getTime() - ally.lastSeenTime) > 16L) {
                continue;
            }
            double d = GeoMath.distance(getX(), getY(), ally.x, ally.y);
            if (d < 90.0 && d > 1e-3) {
                double weight = (90.0 - d) / 90.0;
                sx += ((getX() - ally.x) / d) * weight;
                sy += ((getY() - ally.y) / d) * weight;
                needSep = true;
            }
        }
        if (!needSep) {
            return desiredAngle;
        }
        return Math.atan2(Math.sin(desiredAngle) + sx * 1.4, Math.cos(desiredAngle) + sy * 1.4);
    }

    protected EnemySnapshot getEnemy(String name) {
        return enemies.get(name);
    }

    protected Collection<EnemySnapshot> getAllEnemies() {
        return enemies.values();
    }

    /**
     * Returns the closest living hostile enemy, or {@code null} if none tracked yet.
     */
    protected EnemySnapshot selectClosestHostile() {
        EnemySnapshot best = null;
        double bestDist = Double.POSITIVE_INFINITY;
        for (EnemySnapshot e : enemies.values()) {
            if (!e.alive || e.teammate) {
                continue;
            }
            double d = GeoMath.distance(getX(), getY(), e.x, e.y);
            if (d < bestDist) {
                bestDist = d;
                best = e;
            }
        }
        return best;
    }

    /**
     * Returns the highest-priority hostile target, preferring squad priority orders and low-energy enemies.
     */
    protected EnemySnapshot selectTacticalHostile() {
        if (priorityTargetName != null && getTime() <= priorityExpiryTime) {
            EnemySnapshot forced = enemies.get(priorityTargetName);
            if (forced != null && forced.alive && !forced.teammate) {
                return forced;
            }
        }
        EnemySnapshot best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (EnemySnapshot e : enemies.values()) {
            if (!e.alive || e.teammate) {
                continue;
            }
            double dist = GeoMath.distance(getX(), getY(), e.x, e.y);
            // Lower score = higher priority: blend distance with remaining energy
            double score = dist + e.energy * 3.0;
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    /**
     * Aims the gun at {@code target} and fires when aligned within {@code toleranceRad}.
     */
    protected void aimAndFire(
            EnemySnapshot target, double power, double toleranceRad, boolean useVirtualGun) {
        if (target == null || !target.alive || target.teammate) {
            return;
        }
        double clampedPower = GeoMath.clamp(power, 0.1, Math.min(3.0, Math.max(0.1, getEnergy() - 0.1)));
        double aimAngle = useVirtualGun
                ? virtualGuns.selectBestAim(
                        getX(), getY(), target, clampedPower,
                        getTime(), getBattleFieldWidth(), getBattleFieldHeight(), true)
                : TargetingEngine.circularAim(
                        getX(), getY(), target, clampedPower,
                        getBattleFieldWidth(), getBattleFieldHeight());

        double gunTurn = Utils.normalRelativeAngle(aimAngle - getGunHeadingRadians());
        setTurnGunRightRadians(gunTurn);

        double targetDist = GeoMath.distance(getX(), getY(), target.x, target.y);
        boolean blocked = isFriendlyInLineOfFire(aimAngle, targetDist, clampedPower);
        hudTarget = target;
        hudAimAngle = aimAngle;
        hudBlockedByAlly = blocked;

        if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) <= toleranceRad
                && getEnergy() > clampedPower + 0.05 && !blocked) {
            setFire(clampedPower);
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        boolean teammate = isAlly(e.getName());
        EnemySnapshot snap = enemies.computeIfAbsent(e.getName(), EnemySnapshot::new);
        snap.updateFromScan(e, getX(), getY(), getHeadingRadians(), teammate);
        if (!teammate) {
            virtualGuns.update(snap, getTime(), getBattleFieldWidth(), getBattleFieldHeight());
        }
    }

    @Override
    public void onRobotDeath(RobotDeathEvent e) {
        EnemySnapshot snap = enemies.get(e.getName());
        if (snap != null) {
            snap.alive = false;
        }
        if (e.getName().equals(priorityTargetName)) {
            priorityTargetName = null;
        }
    }

    @Override
    public void onMessageReceived(MessageEvent e) {
        if (!(e.getMessage() instanceof SquadMessage)) {
            return;
        }
        SquadMessage msg = (SquadMessage) e.getMessage();
        if (msg.type == SquadMessage.Type.ALLY_POS) {
            String allyName = e.getSender();
            if (isAlly(allyName)) {
                EnemySnapshot ally = enemies.computeIfAbsent(allyName, EnemySnapshot::new);
                ally.updateFromSquadMessage(msg, getX(), getY());
                ally.teammate = true;
            }
            return;
        }
        if (msg.type == SquadMessage.Type.TARGET_LOCK || msg.type == SquadMessage.Type.PRIORITY_KILL) {
            if (isAlly(msg.targetName)) {
                return;
            }
            EnemySnapshot snap = enemies.computeIfAbsent(msg.targetName, EnemySnapshot::new);
            snap.updateFromSquadMessage(msg, getX(), getY());
            if (msg.type == SquadMessage.Type.PRIORITY_KILL) {
                priorityTargetName = msg.targetName;
                priorityExpiryTime = getTime() + 25L;
            }
        }
    }

    @Override
    public void onHitRobot(HitRobotEvent e) {
        if (isAlly(e.getName()) || e.isMyFault()) {
            moveOrientation = -moveOrientation;
        }
    }

    protected void drawTargetLine(Graphics2D g, EnemySnapshot target, Color color) {
        HudPainter.drawSquadLinks(g, getX(), getY(), enemies.values(), getTime());
        EnemySnapshot drawTarget = (target != null) ? target : hudTarget;
        double aim = (hudTarget != null && drawTarget == hudTarget)
                ? hudAimAngle
                : (drawTarget != null ? GeoMath.angleBetween(getX(), getY(), drawTarget.x, drawTarget.y) : getGunHeadingRadians());
        HudPainter.drawAimAndLane(g, getX(), getY(), drawTarget, aim, hudBlockedByAlly, color);
    }
}
