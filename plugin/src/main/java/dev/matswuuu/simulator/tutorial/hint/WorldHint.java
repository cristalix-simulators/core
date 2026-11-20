package dev.matswuuu.simulator.tutorial.hint;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public abstract class WorldHint extends Hint {

    private boolean showPathArrow;
    private boolean showMarker;
    private boolean showWaypointArrow;

}
