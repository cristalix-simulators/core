package dev.matswuuu.simulator.util;

import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.entity.EntityPlayer;
import dev.xdark.clientapi.entity.EntityPlayerSP;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.AbstractV3;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.V3;
import lombok.experimental.UtilityClass;
import lombok.val;

import java.util.function.DoubleFunction;
import java.util.function.Function;

@UtilityClass
public class VisualUtils {

    public void registerRotation(AbstractElement<?> element,
                                 boolean ignoreParentRotation) {
        element.registerEvent(PreTransformEvent.class, event -> {
            Entity renderViewEntity = Enginex.getMinecraft().getRenderViewEntity();
            MutableV3 rotation = new MutableV3(
                    -renderViewEntity.getPrevRotationPitch(),
                    renderViewEntity.getPrevRotationYaw()
            );

            if (ignoreParentRotation) {
                // The engine composes a child's rotation after its ancestors'
                // (world = parentRotation * localRotation), so to keep the element
                // facing the camera we must cancel the accumulated parent rotation
                // instead of adding to it.
                AbstractElement<?> parent = element.getLastParent();
                while (parent != null && !parent.isWorldContext()) {
                    rotation.subtract(parent.getRotation());
                    parent = parent.getLastParent();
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

    /**
     * Offset in world-context local space from a box center to just past the box's side on the camera's right.
     * World contexts mirror X, so the camera right vector {@code (-cos(yaw), 0, -sin(yaw))} becomes
     * {@code (cos(yaw), 0, -sin(yaw))} locally.
     *
     * @param size   box size in local units
     * @param margin gap between the box side and the returned point
     */
    public V3 getCameraRightOffset(V3 size, double margin) {
        double yaw = Enginex.getMinecraft().getRenderViewEntity().getPrevRotationYaw();
        if (Enginex.getGameSettings().isPlayerInThirdPersonView()) {
            yaw += 180;
        }
        double radYaw = Math.toRadians(yaw);
        double rightX = Math.cos(radYaw);
        double rightZ = -Math.sin(radYaw);

        // Half-extent of the box along the right vector.
        double halfExtent = (Math.abs(rightX) * size.getX() + Math.abs(rightZ) * size.getZ()) / 2;
        double distance = halfExtent + margin;
        return new V3(rightX * distance, 0, rightZ * distance);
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

    public void registerDistanceScale(AbstractElement<?> element,
                                      Function<Double, Double> function) {
        element.registerEvent(PreTransformEvent.class, event -> {
            Entity player = Enginex.getPlayer().getRenderingEntity();
            element.setPos(element.getPos().add(0, 0.01 * (double) Enginex.getPartialTicks(), 0));
            double distance = Enginex.getGameSettings().getInterpolatedPlayerPos().clone()
                    .add(0, player.getEyeHeight(), 0)
                    .distance(element.getPos());
            element.setScale(function.apply(distance));
        });
    }

}
