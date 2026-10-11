package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;

import java.util.UUID;

public abstract class SimulatorPlayerFactory<T extends SimulatorPlayer> {

    protected SimulatorPlayerFactory() {

    }

    public abstract Class<? extends SimulatorPlayerDocument<T>> getDocumentClass();

    public abstract T createPlayer(UUID playerId);

    public void initializeNewPlayer(T simulatorPlayer) {

    }

}
