package dev.matswuuu.simulator.tutorial.hint;

import com.google.gson.annotations.SerializedName;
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
    @SerializedName("pos")
    private double[] pos;
    /**
     * Size of the box in blocks: x, y, z.
     */
    @SerializedName("size")
    private double[] size;
    /**
     * Point of the box placed at {@link #pos}, relative to the box size: x, y, z.
     * Defaults to the bottom center, like an entity position is of its hitbox.
     */
    @SerializedName("origin")
    private double[] origin = {0.5, 0, 0.5};
    /**
     * Alignment of the box relative to its parent: x, y, z.
     */
    @SerializedName("align")
    private double[] align = {0, 0, 0};
    /**
     * Rotation of the box in degrees: x, y, z.
     */
    @SerializedName("rotation")
    private double[] rotation = {0, 0, 0};
    @SerializedName("textSide")
    private WorldHintTextSide textSide = WorldHintTextSide.RIGHT;
    @SerializedName("showPathArrow")
    private boolean showPathArrow;
    @SerializedName("showMarker")
    private boolean showMarker;
    @SerializedName("showWaypointArrow")
    private boolean showWaypointArrow;

}
