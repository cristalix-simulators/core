package dev.matswuuu.simulator.visual.worlddisplay;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Collections;
import java.util.Set;

@Data
public class WorldDisplayConfig {

    private Set<@Valid @NotNull WorldDisplayDefinition> displays = Collections.emptySet();

}