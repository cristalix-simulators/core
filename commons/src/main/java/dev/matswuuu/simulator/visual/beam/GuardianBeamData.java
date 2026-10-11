package dev.matswuuu.simulator.visual.beam;

import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Data
public class GuardianBeamData implements VisualObjectData {

    public static final String TYPE = "guardian-beam";

    private UUID id;
    private String key;
    private double[] startPos;
    private double[] endPos;
    private String texture = "textures/entity/guardian_beam.png";
    private int color = 0xFFFFFF;
    private double scale = 1;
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
