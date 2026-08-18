package dev.matswuuu.simulator.event;

import dev.matswuuu.simulator.player.SimulatorPlayer;

@FunctionalInterface
public interface EventPlayerMetadataProvider<T extends SimulatorPlayer> {

    EventPlayerMetadata getMetadata(T simulatorPlayer);

}
