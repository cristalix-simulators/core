package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import lombok.Data;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

@Data
public abstract class SimulatorPlayer {

    private final UUID id;

    protected SimulatorPlayer(UUID id) {
        this.id = id;
    }

    public abstract SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument();

    public Player getPlayer() {
        return Bukkit.getPlayer(id);
    }

}
