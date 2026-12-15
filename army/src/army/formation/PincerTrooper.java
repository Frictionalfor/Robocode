package army.formation;

import java.awt.Color;

/** Violet pincer flanker assigned by {@link PincerCaptain}. */
public class PincerTrooper extends FormationTrooper {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(170, 50, 220), Color.PINK, Color.MAGENTA, Color.MAGENTA);
    }
}
