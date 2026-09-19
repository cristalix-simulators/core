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

}
