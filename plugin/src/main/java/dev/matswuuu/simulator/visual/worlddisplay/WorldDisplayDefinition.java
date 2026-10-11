package dev.matswuuu.simulator.visual.worlddisplay;

import dev.matswuuu.simulator.visual.display.Display;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class WorldDisplayDefinition {

    @NotBlank
    private String location;
    @NotNull
    private Display display;
    @Min(0)
    private double scale = 1;
    @Size(min = 2, max = 3)
    private double[] size = {};
    private String key;

}