package dev.matswuuu.simulator.world.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class WorldConfig {

    @NotBlank
    private String startingWorldId;
    @NotEmpty
    private Set<SimulatorWorldDefinition> worlds;

}
