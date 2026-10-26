package dev.matswuuu.simulator.tutorial.hint;

import jakarta.validation.constraints.NotBlank;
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

}
