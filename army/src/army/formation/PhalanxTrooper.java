package army.formation;

import java.awt.Color;

/** Steel-Teal shield-wall trooper assigned by {@link PhalanxCaptain}. */
public class PhalanxTrooper extends FormationTrooper {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(0, 165, 180), new Color(180, 255, 255), Color.CYAN, Color.CYAN);
    }
}
