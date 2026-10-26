package dev.matswuuu.simulator.tutorial.hint;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class EntityHintData extends HintData {

    public static final String TYPE = "entity";

    private int entityId;
    private boolean showPathArrow;
    private boolean showMarker;
    private boolean showWaypointArrow;

}
