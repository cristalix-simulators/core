package dev.matswuuu.simulator.visual.worlddisplay;

import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class WorldDisplay extends WorldCompoundDisplay implements VisualObject {

    private UUID objectId;

    public WorldDisplay() {
        setFrustumCulling(false);
        setSize(new V3(1, 1, 1));
    }

    public void apply(WorldDisplayData data) {
        setPos(MessageUtils.from(data.getPos()));
        setSize(MessageUtils.from(data.getSize()));
        setRotation(MessageUtils.from(data.getRotation()));
        setScale(data.getScale());
        apply(data.getDisplay());
    }

}