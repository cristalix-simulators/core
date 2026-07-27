package dev.matswuuu.simulator.visual.display.model;

import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

@Data
public class ModelDisplay implements Display {

    public static final String TYPE = "model";

    private String path;
    private String texturePath;
    private String animation = "idle";
    private float scale = 1;
    private double baseSize = 16;
    private double[] pos = {};
    private double[] rotation = {};

    public boolean isValid() {
        String path = getPath();
        return path != null && !path.isEmpty();
    }

}
