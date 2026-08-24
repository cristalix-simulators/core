package dev.matswuuu.simulator.visual.text;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class VisualTextDefinition {

    @NotBlank
    private String text;
    @Min(0)
    private double scale;
    @NotBlank
    private String location;
    private String key;

}
