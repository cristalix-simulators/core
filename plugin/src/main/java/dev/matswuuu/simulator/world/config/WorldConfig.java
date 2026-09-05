package dev.matswuuu.simulator.world.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
public class WorldConfig {

    @NotBlank
    private String startingWorldId;
    @NotEmpty
    private List<@Valid @NotNull SimulatorWorldDefinition> worlds;
    private Map<@NotBlank String, @NotBlank String> entityGroups = Collections.emptyMap();

}
