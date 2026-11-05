package dev.matswuuu.simulator.visual.text;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.UUID;

@Data
public class WorldTextData implements VisualObjectData {

    public static final String TYPE = "text";

    @SerializedName("id")
    private UUID id;
    @SerializedName("key")
    private String key;
    @SerializedName("text")
    private String text;
    @SerializedName("scale")
    private double scale = 2.5;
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
