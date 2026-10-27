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

}
