package dev.matswuuu.simulator.visual.display.model;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

@Data
public class ModelDisplay implements Display {

    public static final String TYPE = "model";

    @SerializedName("path")
    private String path;
    @SerializedName("texturePath")
    private String texturePath;
    @SerializedName("animation")
    private String animation = "idle";
    @SerializedName("scale")
    private float scale = 1;
    @SerializedName("baseSize")
    private double baseSize = 16;
    @SerializedName("pos")
    private double[] pos = {};
    @SerializedName("rotation")
    private double[] rotation = {};
    @SerializedName("size")
    private double[] size = {};

    public boolean isValid() {
        String path = getPath();
        return path != null && !path.isEmpty();
    }

    @Override
    public ModelDisplay copy() {
        ModelDisplay display = new ModelDisplay();
        copyTo(display);
        return display;
    }

    protected void copyTo(ModelDisplay target) {
        target.setPath(getPath());
        target.setTexturePath(getTexturePath());
        target.setAnimation(getAnimation());
        target.setScale(getScale());
        target.setBaseSize(getBaseSize());
        target.setPos(getPos().clone());
        target.setRotation(getRotation().clone());
    }

}
