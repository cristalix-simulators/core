package dev.matswuuu.simulator.tutorial.hint;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Hint at the location of a Wada world object, looked up by its key.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LocationHint extends WorldHint {

    public static final String TYPE = LocationHintData.TYPE;

    @NotBlank
    private String objectKey;
    /**
     * Size of the hint box in blocks: x, y, z.
     */
    @NotNull
    @Size(min = 3, max = 3)
    private double[] size = {1, 1, 1};

}
