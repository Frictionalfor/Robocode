package army.teamb;

import army.war.RoleRusher;
import java.awt.Color;

/** Team B (Red) Rusher. */
public class RedRusher extends RoleRusher {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(235, 65, 20), Color.YELLOW, Color.RED, Color.ORANGE);
    }
}
