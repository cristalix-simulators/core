package dev.matswuuu.simulator.tutorial.hint;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Hint shown at a point in the world, optionally with the Wada path arrow, marker and waypoint arrow.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class WorldHintData extends HintData {

    private boolean showPathArrow;
    private boolean showMarker;
    private boolean showWaypointArrow;

}
