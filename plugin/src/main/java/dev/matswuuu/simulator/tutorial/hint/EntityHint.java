package dev.matswuuu.simulator.tutorial.hint;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class EntityHint extends Hint {

    public static final String TYPE = EntityHintData.TYPE;

    private String objectKey;
    private String metadataKey = "hint";
    private String metadataValue;
    private boolean showPathArrow;
    private boolean showMarker;
    private boolean showWaypointArrow;

}
