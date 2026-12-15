package army.core;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.util.Collection;

/**
 * Shared War-Room HUD painter for Robocode's onPaint overlay: renders squad radio links,
 * predicted target locks, yellow friendly-fire-blocked lane warnings, and Boss phase rings.
 */
public final class HudPainter {
    private static final Stroke THIN_STROKE = new BasicStroke(1.2f);
    private static final Stroke BOLD_STROKE = new BasicStroke(2.2f);

    private HudPainter() {
    }

    /**
     * Draws faint cyan/green radio tether lines from this tank to all living teammates.
     */
    public static void drawSquadLinks(
            Graphics2D g, double myX, double myY, Collection<EnemySnapshot> snapshots, long now) {
        g.setStroke(THIN_STROKE);
        g.setColor(new Color(0, 220, 200, 90));
        for (EnemySnapshot s : snapshots) {
            if (s.alive && s.teammate && (now - s.lastSeenTime) <= 20L) {
                g.drawLine((int) myX, (int) myY, (int) s.x, (int) s.y);
                g.drawRect((int) s.x - 16, (int) s.y - 16, 32, 32);
            }
        }
    }

    /**
     * Draws the active target lock ring and firing line (yellow warning if held due to friendly fire).
     */
    public static void drawAimAndLane(
            Graphics2D g, double myX, double myY, EnemySnapshot target,
            double aimAngleRad, boolean blockedByAlly, Color lockColor) {
        if (target == null || !target.alive) {
            return;
        }
        g.setStroke(THIN_STROKE);
        g.setColor(blockedByAlly ? new Color(255, 220, 0, 200) : lockColor);
        double dist = GeoMath.distance(myX, myY, target.x, target.y);
        double aimX = myX + Math.sin(aimAngleRad) * dist;
        double aimY = myY + Math.cos(aimAngleRad) * dist;
        g.drawLine((int) myX, (int) myY, (int) aimX, (int) aimY);

        // Target lock ring & crosshair
        g.setColor(lockColor);
        g.drawOval((int) target.x - 20, (int) target.y - 20, 40, 40);
        g.drawLine((int) aimX - 8, (int) aimY, (int) aimX + 8, (int) aimY);
        g.drawLine((int) aimX, (int) aimY - 8, (int) aimX, (int) aimY + 8);
        if (blockedByAlly) {
            g.setColor(Color.YELLOW);
            g.drawString("HOLD FIRE: ALLY", (int) myX - 40, (int) myY + 32);
        }
    }

    /**
     * Draws concentric Raid-Boss aura rings and current combat phase label.
     */
    public static void drawBossHud(
            Graphics2D g, double myX, double myY, int phase, String phaseLabel, Color auraColor) {
        g.setStroke(BOLD_STROKE);
        g.setColor(auraColor);
        int baseRadius = 28 + phase * 6;
        g.drawOval((int) myX - baseRadius, (int) myY - baseRadius, baseRadius * 2, baseRadius * 2);
        g.drawString(phaseLabel, (int) myX - 42, (int) myY + 38);
    }
}
