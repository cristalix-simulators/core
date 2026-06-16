package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.aura.AuraPlayer;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.ResourcePlayer;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import dev.matswuuu.simulator.world.SimulatorWorld;
import lombok.Data;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;

@Data
public abstract class SimulatorPlayer
        implements AuraPlayer, ResourcePlayer {

    private final UUID id;
    private Map<String, Integer> purchasedDonate = new HashMap<>();
    private Map<String, GameResource> resources = new HashMap<>();
    private List<Aura> auras = new ArrayList<>();
    private UUID activeAuraId;

    private boolean modsLoaded;
    private SimulatorWorld currentWorld;
    private Map<String, Integer> fakeBalance = new HashMap<>();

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

    @Override
    public GameResource getResource(String name) {
        return resources.get(name);
    }

    @Override
    public void addResource(GameResource resource) {
        Objects.requireNonNull(resource, "resource");

        String name = resource.getName();
        GameResource existing = resources.get(name);
        if (existing != null) {
            existing.setValue(Math.max(0, existing.getValue() + resource.getValue()));
        } else {
            resources.put(name, resource);
        }
    }

}
