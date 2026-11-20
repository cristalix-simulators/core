package dev.matswuuu.simulator.visual.worlddisplay;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

import java.util.UUID;

@Data
public class WorldDisplayData implements VisualObjectData {

    public static final String TYPE = "world-display";

    @SerializedName("id")
    private UUID id;
    @SerializedName("key")
    private String key;
    @SerializedName("display")
    private Display display;
    @SerializedName("size")
    private double[] size = {};
    @SerializedName("pos")
    private double[] pos;
    @SerializedName("rotation")
    private double[] rotation = {};
    @SerializedName("scale")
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
