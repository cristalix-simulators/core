package dev.matswuuu.simulator.world.config;

import dev.matswuuu.simulator.world.SimulatorWorld;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public abstract class AbstractWorldDefinition {

    @NotNull
    private MapProperties map;
    private long constantTime = SimulatorWorld.NO_CONSTANT_TIME;

}
