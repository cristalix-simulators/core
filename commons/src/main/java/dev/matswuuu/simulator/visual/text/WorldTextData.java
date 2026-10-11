package dev.matswuuu.simulator.visual.text;

import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.UUID;

@Data
public class WorldTextData implements VisualObjectData {

    public static final String TYPE = "text";

    private UUID id;
    private String key;
    private String text;
    private double scale = 2.5;
    private double[] pos;
    private double[] rotation;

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
