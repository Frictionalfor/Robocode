package army.teama;

import army.war.RoleHeavy;
import java.awt.Color;

/** Team A (Blue) Heavy tank. */
public class BlueHeavy extends RoleHeavy {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(15, 45, 135), new Color(180, 220, 255), Color.CYAN, Color.WHITE);
    }
}
