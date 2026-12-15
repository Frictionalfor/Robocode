package army.core;

import java.io.Serializable;

/**
 * Radio telemetry message exchanged between {@code TeamRobot} and {@code Droid} squadmates.
 */
public class SquadMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Type {
        TARGET_LOCK,
        PRIORITY_KILL,
        RALLY_POINT,
        COMMANDER_POS,
        ALLY_POS,
        FORMATION_ORDER
    }

    public final Type type;
    public final String targetName;
    public final double targetX;
    public final double targetY;
    public final double targetHeading;
    public final double targetVelocity;
    public final double targetEnergy;
    public final long time;

    public SquadMessage(
            Type type, String targetName,
            double targetX, double targetY,
            double targetHeading, double targetVelocity, double targetEnergy, long time) {
        this.type = type;
        this.targetName = targetName;
        this.targetX = targetX;
        this.targetY = targetY;
        this.targetHeading = targetHeading;
        this.targetVelocity = targetVelocity;
        this.targetEnergy = targetEnergy;
        this.time = time;
    }
}
