package dev.matswuuu.simulator.visual;

import lombok.Data;

@Data
public class ModelDisplay {

    private String path;
    private String texturePath;
    private String animation = "idle";
    private float scale = 1;
    private double[] pos = {};
    private double[] rotation = {};

    public boolean isValid() {
        String path = getPath();
        return path != null && !path.isEmpty();
    }

}
