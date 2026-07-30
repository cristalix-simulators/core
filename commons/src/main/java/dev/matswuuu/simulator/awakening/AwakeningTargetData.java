package dev.matswuuu.simulator.awakening;

import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

import java.util.UUID;

@Data
public class AwakeningTargetData implements VisualObjectData {

    public static final String TYPE = "awakening-target";

    private UUID id;
    private Display display;
    private double[] pos;

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getType() {
        return TYPE;
    }

}
