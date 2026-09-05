package dev.matswuuu.simulator.world.provider;

import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.WorldEntity;
import dev.matswuuu.simulator.world.config.SimulatorWorldDefinition;

import java.util.List;

public interface WorldEntityProvider {

    List<? extends WorldEntity> getEntities(SimulatorWorldDefinition worldDefinition,
                                            SimulatorWorld simulatorWorld);

}
