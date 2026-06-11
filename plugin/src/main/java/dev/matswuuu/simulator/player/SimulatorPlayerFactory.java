package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;

import java.util.UUID;

public abstract class SimulatorPlayerFactory {

    public abstract Class<? extends SimulatorPlayerDocument<?>> getDocumentClass();

    public abstract SimulatorPlayer createPlayer(UUID playerId);

}
