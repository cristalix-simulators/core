package dev.matswuuu.simulator.awakening;

import dev.matswuuu.simulator.awakening.AwakeningTargetData;
import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.matswuuu.simulator.element.CompoundDisplay;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class AwakeningTarget extends WorldCompoundDisplay implements VisualObject {

    private UUID objectId;

    public AwakeningTarget() {
        setSize(new V3(2, 2, 1));
    }

    public void apply(AwakeningTargetData data) {
        setPos(MessageUtils.from(data.getPos()));
        apply(data.getDisplay());
    }

}
