package army.formation;

import army.core.GeoMath;

import java.awt.Color;
import java.awt.geom.Point2D;

/**
 * Pincer Captain: splits its troopers into left and right flanking wings (+72/-72 deg)
 * around the enemy centroid to trap opponents in crossfire.
 */
public class PincerCaptain extends FormationCommander {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(120, 25, 165), Color.MAGENTA, Color.WHITE, Color.MAGENTA);
    }

    @Override
    protected Point2D.Double computeSlotForIndex(
            int slotIndex, int totalSlots, double enemyCenterX, double enemyCenterY) {
        double fromEnemiesToMe = GeoMath.angleBetween(enemyCenterX, enemyCenterY, getX(), getY());
        boolean rightWing = (slotIndex % 2) == 0;
        double flankAngle = fromEnemiesToMe + (rightWing ? 1.0 : -1.0) * Math.toRadians(68.0 + (slotIndex / 2) * 28.0);
        return GeoMath.project(enemyCenterX, enemyCenterY, flankAngle, 225.0);
    }
}
