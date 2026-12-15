package army.teamb;

import army.war.RoleHeavy;
import java.awt.Color;

/** Team B (Red) Heavy tank. */
public class RedHeavy extends RoleHeavy {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(130, 15, 20), new Color(255, 190, 50), Color.ORANGE, Color.RED);
    }
}
