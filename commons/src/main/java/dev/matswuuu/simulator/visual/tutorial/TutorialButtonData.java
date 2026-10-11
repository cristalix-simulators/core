package dev.matswuuu.simulator.visual.tutorial;

import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.UUID;

@Data
public class TutorialButtonData implements VisualObjectData {

    public static final String TYPE = "tutorial-button";

    private UUID id;
    private String key;
    private double[] size = new double[] {14, 14};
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
