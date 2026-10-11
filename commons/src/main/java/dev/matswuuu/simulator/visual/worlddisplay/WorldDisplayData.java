package dev.matswuuu.simulator.visual.worlddisplay;

import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

import java.util.UUID;

@Data
public class WorldDisplayData implements VisualObjectData {

    public static final String TYPE = "world-display";

    private UUID id;
    private String key;
    private Display display;
    private double[] size = {};
    private double[] pos;
    private double[] rotation = {};
    private double scale = 1;

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getKey() {
        return key;
    }

}
