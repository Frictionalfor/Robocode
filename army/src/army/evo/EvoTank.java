package army.evo;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.TargetingEngine;
import robocode.BulletHitEvent;
import robocode.BulletMissedEvent;
import robocode.DeathEvent;
import robocode.HitByBulletEvent;
import robocode.RobocodeFileOutputStream;
import robocode.RoundEndedEvent;
import robocode.WinEvent;
import robocode.util.Utils;

import java.awt.Color;
import java.awt.Graphics2D;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintStream;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Self-evolving persistent learning tank. Saves per-opponent movement and gun gene fitness
 * across rounds and battles via {@link #getDataFile(String)} and {@link RobocodeFileOutputStream}.
 */
public class EvoTank extends ArmyBotBase {
    private static final String DATA_FILE = "evotank_genes.txt";
    private static final String[] MOVE_NAMES = {"PERP_ORBIT", "ANTI_GRAV", "CHAOS_JITTER"};
    private static final String[] GUN_NAMES = {"HEAD_ON", "LINEAR", "CIRCULAR"};

    private static final class OpponentProfile {
        final double[] moveScores = {1.0, 1.0, 1.0};
        final double[] gunScores = {0.5, 1.0, 1.2};
    }

    private final Map<String, OpponentProfile> profiles = new LinkedHashMap<>();
    private String activeOpponent = "GLOBAL";
    private int activeMoveGene = 0;
    private int activeGunGene = 2;
    private long nextJitterTime = 0;
    private boolean savedThisRound = false;

    @Override
    protected void configureColors() {
        applyFactionColors(new Color(0, 185, 120), new Color(240, 255, 80), Color.GREEN, Color.GREEN);
    }

    @Override
    public void run() {
        initArmyBot();
        loadProfiles();
        savedThisRound = false;
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            EnemySnapshot target = selectClosestHostile();
            if (target != null && !target.name.equals(activeOpponent)) {
                activeOpponent = normalizeOpponentKey(target.name);
                selectGenesFor(activeOpponent);
            }

            executeMoveGene(target);
            if (target != null) {
                executeGunGene(target);
            }

            updateRadar(target);
            execute();
        }
    }

    private String normalizeOpponentKey(String rawName) {
        // Strip "(1)" / "*" suffixes so evolved stats transfer across duplicate spawns
        return rawName.replaceAll("\\s*\\(\\d+\\)$", "").replace("*", "").trim();
    }

    private void selectGenesFor(String oppKey) {
        OpponentProfile prof = profiles.computeIfAbsent(oppKey, k -> new OpponentProfile());
        activeMoveGene = pickEpsilonGreedy(prof.moveScores, 0.15);
        activeGunGene = pickEpsilonGreedy(prof.gunScores, 0.15);
    }

    private int pickEpsilonGreedy(double[] scores, double epsilon) {
        if (Math.random() < epsilon) {
            return (int) (Math.random() * scores.length);
        }
        int best = 0;
        for (int i = 1; i < scores.length; i++) {
            if (scores[i] > scores[best]) {
                best = i;
            }
        }
        return best;
    }

    private void executeMoveGene(EnemySnapshot target) {
        double moveAngle;
        if (activeMoveGene == 1 || target == null) {
            setMaxVelocity(8.0);
            moveAngle = GeoMath.computeAntiGravityAngle(
                    getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                    getAllEnemies(), 4200.0, 20000.0);
        } else if (activeMoveGene == 2) {
            if (getTime() >= nextJitterTime) {
                setMaxVelocity(4.5 + Math.random() * 3.5);
                if (Math.random() < 0.5) {
                    moveOrientation = -moveOrientation;
                }
                nextJitterTime = getTime() + 8 + (long) (Math.random() * 10);
            }
            double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
            moveAngle = bearing + moveOrientation * (Math.PI / 2.0);
        } else {
            setMaxVelocity(8.0);
            double bearing = GeoMath.angleBetween(getX(), getY(), target.x, target.y);
            double distAdjust = GeoMath.clamp((target.distance - 260.0) / 280.0, -0.45, 0.45);
            moveAngle = bearing + moveOrientation * (Math.PI / 2.0 - distAdjust);
        }
        GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 145.0, 24.0, 105.0);
    }

    private void executeGunGene(EnemySnapshot target) {
        double power = TargetingEngine.chooseBulletPower(target.distance, getEnergy(), target.energy);
        double aimAngle;
        if (activeGunGene == 0) {
            aimAngle = TargetingEngine.headOnAim(getX(), getY(), target.x, target.y);
        } else if (activeGunGene == 1) {
            aimAngle = TargetingEngine.linearAim(
                    getX(), getY(), target, power, getBattleFieldWidth(), getBattleFieldHeight());
        } else {
            aimAngle = TargetingEngine.circularAim(
                    getX(), getY(), target, power, getBattleFieldWidth(), getBattleFieldHeight());
        }

        hudTarget = target;
        hudAimAngle = aimAngle;
        hudBlockedByAlly = isFriendlyInLineOfFire(
                aimAngle, GeoMath.distance(getX(), getY(), target.x, target.y), power);

        setTurnGunRightRadians(Utils.normalRelativeAngle(aimAngle - getGunHeadingRadians()));
        if (getGunHeat() == 0.0 && Math.abs(getGunTurnRemainingRadians()) <= 0.065
                && getEnergy() > power + 0.1 && !hudBlockedByAlly) {
            setFire(power);
        }
    }

    private OpponentProfile activeProfile() {
        return profiles.computeIfAbsent(activeOpponent, k -> new OpponentProfile());
    }

    @Override
    public void onBulletHit(BulletHitEvent e) {
        OpponentProfile prof = profiles.computeIfAbsent(
                normalizeOpponentKey(e.getName()), k -> new OpponentProfile());
        prof.gunScores[activeGunGene] += 4.0;
    }

    @Override
    public void onBulletMissed(BulletMissedEvent e) {
        OpponentProfile prof = activeProfile();
        prof.gunScores[activeGunGene] = Math.max(-10.0, prof.gunScores[activeGunGene] - 0.7);
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        OpponentProfile prof = activeProfile();
        prof.moveScores[activeMoveGene] = Math.max(-15.0, prof.moveScores[activeMoveGene] - 2.0);
        if (activeMoveGene != 1) {
            moveOrientation = -moveOrientation;
        }
    }

    @Override
    public void onWin(WinEvent e) {
        activeProfile().moveScores[activeMoveGene] += 15.0;
        saveProfilesOnce();
    }

    @Override
    public void onDeath(DeathEvent e) {
        activeProfile().moveScores[activeMoveGene] = Math.max(-15.0, activeProfile().moveScores[activeMoveGene] - 6.0);
        saveProfilesOnce();
    }

    @Override
    public void onRoundEnded(RoundEndedEvent e) {
        saveProfilesOnce();
    }

    private void loadProfiles() {
        try {
            File file = getDataFile(DATA_FILE);
            if (file == null || !file.exists()) {
                return;
            }
            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] parts = line.split("\\|");
                    if (parts.length != 7) {
                        continue;
                    }
                    OpponentProfile p = new OpponentProfile();
                    p.moveScores[0] = Double.parseDouble(parts[1]);
                    p.moveScores[1] = Double.parseDouble(parts[2]);
                    p.moveScores[2] = Double.parseDouble(parts[3]);
                    p.gunScores[0] = Double.parseDouble(parts[4]);
                    p.gunScores[1] = Double.parseDouble(parts[5]);
                    p.gunScores[2] = Double.parseDouble(parts[6]);
                    profiles.put(parts[0], p);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void saveProfilesOnce() {
        if (savedThisRound) {
            return;
        }
        savedThisRound = true;
        try {
            File file = getDataFile(DATA_FILE);
            if (file == null) {
                return;
            }
            try (PrintStream ps = new PrintStream(new RobocodeFileOutputStream(file))) {
                for (Map.Entry<String, OpponentProfile> entry : profiles.entrySet()) {
                    OpponentProfile p = entry.getValue();
                    ps.printf("%s|%.2f|%.2f|%.2f|%.2f|%.2f|%.2f%n",
                            entry.getKey(),
                            p.moveScores[0], p.moveScores[1], p.moveScores[2],
                            p.gunScores[0], p.gunScores[1], p.gunScores[2]);
                }
            }
        } catch (IOException | RuntimeException ignored) {
        }
    }

    @Override
    public void onPaint(Graphics2D g) {
        g.setColor(Color.GREEN);
        g.drawString("EVO MOVE: " + MOVE_NAMES[activeMoveGene] + " | GUN: " + GUN_NAMES[activeGunGene],
                (int) getX() - 80, (int) getY() + 36);
        drawTargetLine(g, selectClosestHostile(), Color.GREEN);
    }
}
