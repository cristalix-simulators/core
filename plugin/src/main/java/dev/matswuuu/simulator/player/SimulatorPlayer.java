package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.aura.AuraPlayer;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import lombok.Data;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Data
public abstract class SimulatorPlayer
        implements AuraPlayer {

    private final UUID id;
    private List<Aura> auras = new ArrayList<>();
    private UUID activeAuraId;

    private boolean modsLoaded;

    protected SimulatorPlayer(UUID id) {
        this.id = id;
    }

    public abstract SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument();

    public Player getPlayer() {
        return Bukkit.getPlayer(id);
    }

    @Override
    public List<Aura> getAuras() {
        return auras;
    }

    @Override
    public Optional<Aura> getActiveAura() {
        return getAura(activeAuraId);
    }

}
