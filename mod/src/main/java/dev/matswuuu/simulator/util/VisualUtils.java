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

    public void registerRotation(AbstractElement<?> element,
                                 boolean ignoreParentRotation) {
        element.registerEvent(PreTransformEvent.class, event -> {
            V3 totalRotation = new V3();
//            if (ignoreParentRotation) {
//                AbstractElement<?> upper = element.getUpperParent();
//                while (upper != null) {
//                    totalRotation.add(upper.getRotation());
//                    upper = upper.getUpperParent();
//                }
//            }

            Entity renderViewEntity = Enginex.getMinecraft().getRenderViewEntity();
            MutableV3 rotation = new MutableV3(
                    -renderViewEntity.getPrevRotationPitch(),
                    renderViewEntity.getPrevRotationYaw()
            );
            if (Enginex.getGameSettings().isPlayerInThirdPersonView()) {
                rotation.add(0, 180, 0).multiply(-1, 1, 1);
            }
            element.setRotation(new V3(rotation).add(totalRotation));
        });
    }

    public void registerRotation(AbstractElement<?> element) {
        registerRotation(element, true);
    }

}
