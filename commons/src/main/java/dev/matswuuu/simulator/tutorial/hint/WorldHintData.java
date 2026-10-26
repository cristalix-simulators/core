package dev.matswuuu.simulator.tutorial.hint;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Hint shown as a box in the world, optionally with the Wada path arrow, marker and waypoint arrow.
 * The target is resolved on the server, so the client only draws what it receives.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class WorldHintData extends HintData {

    public static final String TYPE = "world";

    /**
     * Bottom center of the box in world coordinates: x, y, z.
     */
    private double[] pos;
    /**
     * Size of the box in blocks: x, y, z.
     */
    private double[] size;
    private boolean showPathArrow;
    private boolean showMarker;
    private boolean showWaypointArrow;

}
