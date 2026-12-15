package army.teamb;

import army.war.RoleSniper;
import java.awt.Color;

/** Team B (Red) Sniper. */
public class RedSniper extends RoleSniper {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(190, 25, 35), Color.YELLOW, Color.ORANGE, Color.YELLOW);
    }
}
