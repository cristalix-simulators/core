package dev.matswuuu.simulator.world.config;

import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import dev.matswuuu.simulator.world.SimulatorWorld;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SimulatorWorldDefinition {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    @NotNull
    private TextureDisplay previewTexture;
    @NotNull
    private MapProperties map;
    private long constantTime = SimulatorWorld.NO_CONSTANT_TIME;

}
