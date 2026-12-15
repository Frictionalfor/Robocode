package army.teama;

import army.war.RoleSniper;
import java.awt.Color;

/** Team A (Blue) Sniper. */
public class BlueSniper extends RoleSniper {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(20, 75, 200), Color.CYAN, Color.WHITE, Color.CYAN);
    }
}
