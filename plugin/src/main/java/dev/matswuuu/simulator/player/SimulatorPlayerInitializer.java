package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.world.SimulatorWorldService;

public abstract class SimulatorPlayerInitializer<T extends SimulatorPlayer> {

    private final SimulatorWorldService worldService;

    protected SimulatorPlayerInitializer(SimulatorWorldService worldService) {
        this.worldService = worldService;
    }

    public void initializeData(T simulatorPlayer) {

    }

    public void initializePlayer(T simulatorPlayer) {
        worldService.teleport(simulatorPlayer, worldService.getStartingWorld());
    }

    public void initializeMods(T simulatorPlayer) {

    }

}
