package dev.matswuuu.simulator.player.persistence;

import dev.matswuuu.simulator.game.aura.persistent.AuraDocument;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
public abstract class SimulatorPlayerDocument<T extends SimulatorPlayer> {

    private UUID id;
    private List<AuraDocument> auras = new ArrayList<>();

    protected abstract T createPlayer(UUID playerId);

    public void write(T simulatorPlayer) {
        setId(simulatorPlayer.getId());
    }

    public T read() {
        T simulatorPlayer = createPlayer(id);
        return simulatorPlayer;
    }

}
