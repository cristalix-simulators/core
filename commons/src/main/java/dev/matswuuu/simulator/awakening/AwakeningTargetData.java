package dev.matswuuu.simulator.awakening;

import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.worlddisplay.WorldDisplayData;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.UUID;

@EqualsAndHashCode(callSuper = true)
@Data
public class AwakeningTargetData extends WorldDisplayData implements VisualObjectData {

    public static final String TYPE = "awakening-target";

    @Override
    public String getType() {
        return TYPE;
    }

}
