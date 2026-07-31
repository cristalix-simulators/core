package dev.matswuuu.simulator.visual.worlddisplay;

import lombok.Data;

import java.util.Collections;
import java.util.Set;

@Data
public class WorldDisplayConfig {

    private Set<WorldDisplayDefinition> displays = Collections.emptySet();

}