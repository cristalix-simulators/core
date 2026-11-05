package dev.matswuuu.simulator.visual.tutorial;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.UUID;

@Data
public class TutorialButtonData implements VisualObjectData {

    public static final String TYPE = "tutorial-button";

    @SerializedName("id")
    private UUID id;
    @SerializedName("key")
    private String key;
    @SerializedName("size")
    private double[] size = new double[] {14, 14};
    @SerializedName("pos")
    private double[] pos;
    @SerializedName("rotation")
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
