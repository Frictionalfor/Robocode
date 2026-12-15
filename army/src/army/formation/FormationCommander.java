package army.formation;

import army.core.ArmyBotBase;
import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.RadarUtils;
import army.core.SquadMessage;
import army.core.TargetingEngine;
import robocode.HitByBulletEvent;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Base formation officer that computes the enemy team centroid and assigns personalized
 * geometric formation coordinates to each living squadmate via {@code FORMATION_ORDER}.
 */
public abstract class FormationCommander extends ArmyBotBase {
    private long nextOrderTime = 0;

    protected abstract Point2D.Double computeSlotForIndex(
            int slotIndex, int totalSlots, double enemyCenterX, double enemyCenterY);

    @Override
    public void run() {
        initArmyBot();
        RadarUtils.continuousMeleeSweep(this);

        while (true) {
            broadcastAllyPos();
            EnemySnapshot target = selectTacticalHostile();
            issueFormationOrders();

            double moveAngle = GeoMath.computeAntiGravityAngle(
                    getX(), getY(), getBattleFieldWidth(), getBattleFieldHeight(),
                    getAllEnemies(), 4200.0, 22000.0);

            if (target != null) {
                double power = TargetingEngine.chooseBulletPower(
                        target.distance, getEnergy(), target.energy);
                aimAndFire(target, power, 0.07, true);
            }

            moveAngle = applyAllySeparation(moveAngle);
            GeoMath.moveSmoothToward(this, moveAngle, moveOrientation, 145.0, 24.0, 100.0);
            updateRadar(target);
            execute();
        }
    }

    private void issueFormationOrders() {
        String[] rawTeammates = getTeammates();
        if (rawTeammates == null || getTime() < nextOrderTime) {
            return;
        }
        nextOrderTime = getTime() + 3L;

        double ex = 0.0;
        double ey = 0.0;
        int enemyCount = 0;
        for (EnemySnapshot e : getAllEnemies()) {
            if (e.alive && !e.teammate) {
                ex += e.x;
                ey += e.y;
                enemyCount++;
            }
        }
        if (enemyCount == 0) {
            ex = getBattleFieldWidth() / 2.0;
            ey = getBattleFieldHeight() / 2.0;
        } else {
            ex /= enemyCount;
            ey /= enemyCount;
        }

        List<String> livingAllies = new ArrayList<>();
        for (String mate : rawTeammates) {
            EnemySnapshot snap = getEnemy(mate);
            if (snap == null || snap.alive) {
                livingAllies.add(mate);
            }
        }
        String[] sorted = livingAllies.toArray(new String[0]);
        Arrays.sort(sorted);

        for (int i = 0; i < sorted.length; i++) {
            Point2D.Double slot = computeSlotForIndex(i, sorted.length, ex, ey);
            Point2D.Double clamped = GeoMath.clampToField(
                    slot.x, slot.y, 38.0, getBattleFieldWidth(), getBattleFieldHeight());
            try {
                sendMessage(sorted[i], new SquadMessage(
                        SquadMessage.Type.FORMATION_ORDER, sorted[i],
                        clamped.x, clamped.y, 0.0, 0.0, 0.0, getTime()));
            } catch (IOException ignored) {
            }
        }
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        moveOrientation = -moveOrientation;
    }

    @Override
    public void onPaint(Graphics2D g) {
        drawTargetLine(g, selectTacticalHostile(), Color.WHITE);
    }
}
