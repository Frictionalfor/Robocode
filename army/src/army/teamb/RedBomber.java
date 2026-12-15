package army.teamb;

import army.war.RoleBomber;
import java.awt.Color;

/** Team B (Red) Bomber tank. */
public class RedBomber extends RoleBomber {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(195, 45, 90), new Color(255, 210, 40), Color.YELLOW, new Color(255, 110, 40));
    }
}
