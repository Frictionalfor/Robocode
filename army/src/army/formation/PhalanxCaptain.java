package army.formation;

import army.core.GeoMath;

import java.awt.Color;
import java.awt.geom.Point2D;

/**
 * Phalanx Captain: arranges its 4 troopers into a tight shield-wall line 130 px ahead
 * of itself, facing perpendicular to the enemy squad centroid.
 */
public class PhalanxCaptain extends FormationCommander {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(0, 110, 130), Color.WHITE, Color.CYAN, Color.CYAN);
    }

    @Override
    protected Point2D.Double computeSlotForIndex(
            int slotIndex, int totalSlots, double enemyCenterX, double enemyCenterY) {
        double facing = GeoMath.angleBetween(getX(), getY(), enemyCenterX, enemyCenterY);
        Point2D.Double wallCenter = GeoMath.project(getX(), getY(), facing, 135.0);
        double lateralAngle = facing + Math.PI / 2.0;
        double offset = (slotIndex - (totalSlots - 1) / 2.0) * 95.0;
        return GeoMath.project(wallCenter.x, wallCenter.y, lateralAngle, offset);
    }
}
