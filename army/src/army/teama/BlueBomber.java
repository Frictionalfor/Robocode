package army.teama;

import army.war.RoleBomber;
import java.awt.Color;

/** Team A (Blue) Bomber tank. */
public class BlueBomber extends RoleBomber {
    @Override
    protected void configureColors() {
        applyFactionColors(new Color(55, 65, 210), new Color(0, 230, 210), Color.WHITE, new Color(80, 255, 255));
    }
}
