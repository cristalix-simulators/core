package dev.matswuuu.simulator.player.persistence;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.Data;

import java.util.UUID;

@Data
public abstract class SimulatorPlayerDocument<T extends SimulatorPlayer> {

    private UUID id;

    protected abstract T createPlayer(UUID playerId);

    public void write(T simulatorPlayer) {
        setId(simulatorPlayer.getId());
    }

    public T read() {
        T simulatorPlayer = createPlayer(id);
        return simulatorPlayer;
    }

}
