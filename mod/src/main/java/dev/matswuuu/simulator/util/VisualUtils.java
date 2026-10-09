package dev.matswuuu.simulator.util;

import dev.xdark.clientapi.entity.Entity;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.V3;
import lombok.experimental.UtilityClass;

@UtilityClass
public class VisualUtils {

    private boolean isQuarterTurn(double yaw) {
        double normalized = ((yaw % 180.0) + 180.0) % 180.0;
        return Math.abs(normalized - 90.0) < 1e-3;
    }

    public void registerRotation(AbstractElement<?> element,
                                 boolean ignoreParentRotation) {
        element.registerEvent(PreTransformEvent.class, event -> {
            Entity renderViewEntity = Enginex.getMinecraft().getRenderViewEntity();
            MutableV3 rotation = new MutableV3(
                    -renderViewEntity.getPrevRotationPitch(),
                    renderViewEntity.getPrevRotationYaw()
            );

            if (ignoreParentRotation) {
                AbstractElement<?> parent = element.getLastParent();
                while (parent != null && !parent.isWorldContext()) {
                    V3 parentRotation = parent.getRotation();
                    if (isQuarterTurn(parentRotation.getY())) {
                        rotation.multiply(-1, 1, 1);
                    }

                    rotation.add(new V3(parentRotation.getX(), parentRotation.getY()));
                    parent = parent.getUpperParent();
                }
            }

            if (Enginex.getGameSettings().isPlayerInThirdPersonView()) {
                rotation.add(0, 180, 0).multiply(-1, 1, 1);
            }
            element.setRotation(new V3(rotation));
        });
    }

    public void registerRotation(AbstractElement<?> element) {
        registerRotation(element, true);
    }

    public V3 rotateSize(V3 size, V3 rotation) {
        double radX = Math.toRadians(rotation.getX());
        double radY = Math.toRadians(rotation.getY());
        double radZ = Math.toRadians(rotation.getZ());

        double x = size.getX();
        double y = size.getY();
        double z = size.getZ();

        // Rotate around X axis (pitch)
        double cosX = Math.cos(radX);
        double sinX = Math.sin(radX);
        double y1 = y * cosX - z * sinX;
        double z1 = y * sinX + z * cosX;

        // Rotate around Y axis (yaw)
        double cosY = Math.cos(radY);
        double sinY = Math.sin(radY);
        double x1 = x * cosY - z1 * sinY;
        double z2 = x * sinY + z1 * cosY;

        // Rotate around Z axis (roll)
        double cosZ = Math.cos(radZ);
        double sinZ = Math.sin(radZ);
        double x3 = x1 * cosZ - y1 * sinZ;
        double y3 = x1 * sinZ + y1 * cosZ;

        return new V3(x3, y3, z2);
    }

    public V3 worldSize(V3 size, V3 rotation) {
        if (size.getZ() == 0) {
            size = size.addZ(4);
        }
        return rotateSize(size, rotation);
    }

}
