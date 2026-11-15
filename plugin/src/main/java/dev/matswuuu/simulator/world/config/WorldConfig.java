package dev.matswuuu.simulator.world.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Data
public class WorldConfig {

    @NotBlank
    private String startingWorldId;
    @NotEmpty
    private List<@Valid @NotNull SimulatorWorldDefinition> worlds;
    private Map<@NotBlank String, @NotBlank String> entityGroups = Collections.emptyMap();
    /**
     * The world objects the config defines, by the id of the world they belong to.
     * <p>
     * A virtual object is one the map does not have: a point at a spot nothing was built on, a
     * cube around an arena that is not part of the map data. It is registered in the map of its
     * world while that world loads, so it is found by every lookup that goes through the map.
     */
    private Map<@NotBlank String, @Valid @NotNull List<@Valid @NotNull WorldObjectDefinition>> virtualObjects = Collections.emptyMap();

}
