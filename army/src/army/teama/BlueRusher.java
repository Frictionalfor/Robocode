package army.teama;

import army.war.RoleRusher;
import java.awt.Color;

/** Team A (Blue) Rusher. */
public class BlueRusher extends RoleRusher {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(0, 145, 255), Color.WHITE, Color.CYAN, new Color(100, 220, 255));
    }
}
