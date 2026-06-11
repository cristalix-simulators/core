package dev.matswuuu.simulator.world;

import dev.matswuuu.world.BaseWorld;
import lombok.Data;

@Data
public class SimulatorWorld {

    private final String id;
    private final String displayName;
    private final BaseWorld map;

}
