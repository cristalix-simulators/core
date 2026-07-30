package dev.matswuuu.simulator.visual;

import org.bukkit.Location;

public interface RotatableWorldObject {

    private static double normalizeRotation(float rotation) {
        double normalized = rotation % 360;
        return normalized < 0 ? normalized + 360 : normalized;
    }

    void setLocation(Location location);

    void setRotation(double[] rotation);

    default void setRotation(float yaw, float pitch) {
        setRotation(new double[] {
                normalizeRotation(pitch),
                normalizeRotation(yaw),
                0
        });
    }

    default void setLocationAndRotation(Location location) {
        setLocation(location);
        setRotation(location.getYaw(), location.getPitch());
    }

}
