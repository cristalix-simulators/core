package dev.matswuuu.simulator.visual.beam;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Data
public class GuardianBeamData implements VisualObjectData {

    public static final String TYPE = "guardian-beam";

    @SerializedName("id")
    private UUID id;
    @SerializedName("key")
    private String key;
    @SerializedName("startPos")
    private double[] startPos;
    @SerializedName("endPos")
    private double[] endPos;
    @SerializedName("texture")
    private String texture = "textures/entity/guardian_beam.png";
    @SerializedName("color")
    private int color = 0xFFFFFF;
    @SerializedName("scale")
    private double scale = 1;
    @SerializedName("colorOverrides")
    private Map<Integer, Integer> colorOverrides = new HashMap<>();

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
