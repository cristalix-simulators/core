package dev.matswuuu.simulator.tutorial.hint;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Hint at the location of a Wada world object, looked up by its key. Falls back to the unique
 * world point named {@code pointName} when no object is found for {@code objectKey}.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LocationHint extends WorldHint {

    public static final String TYPE = "location";

    private String objectKey;
    private String point;
    /**
     * Size of the hint box in blocks: x, y, z.
     */
    @NotNull
    @Size(min = 3, max = 3)
    private double[] size;
    /**
     * Point of the box placed at the location, relative to the box size: x, y, z.
     * Defaults to the bottom center.
     */
    @NotNull
    @Size(min = 3, max = 3)
    private double[] origin = {0.5, 0, 0.5};
    /**
     * Alignment of the box relative to its parent: x, y, z.
     */
    @NotNull
    @Size(min = 3, max = 3)
    private double[] align = {0, 0, 0};
    /**
     * Rotation of the box in degrees: x, y, z.
     */
    @NotNull
    @Size(min = 3, max = 3)
    private double[] rotation = {0, 0, 0};

}
