package dev.matswuuu.simulator.world.config;

import lombok.Data;

@Data
public class SimulatorWorldDefinition {

    private String id;
    private String displayName;
    private MapProperties map;
    private long constantTime = -1;

}
