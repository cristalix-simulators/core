package dev.matswuuu.simulator.player;

import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.game.aura.AuraPlayer;
import dev.matswuuu.simulator.game.pet.PetPlayer;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.game.resource.ResourcePlayer;
import dev.matswuuu.simulator.lootbox.PlayerLootBoxStore;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import dev.matswuuu.simulator.rebirth.RebornPlayer;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatHolder;
import dev.matswuuu.simulator.world.*;
import lombok.Data;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;

@Data
public abstract class SimulatorPlayer
        implements StatHolder, RebornPlayer, ResourcePlayer, AuraPlayer, PetPlayer {

    private final UUID id;
    private Map<String, Integer> purchasedDonate = new HashMap<>();
    private int rebirth;
    private Map<String, GameResource> resources = new HashMap<>();
    private List<Aura> auras = new ArrayList<>();
    private UUID activeAuraId;
    private List<Pet> pets = new ArrayList<>();
    private UUID activePetId;
    private PlayerLootBoxStore lootBoxStore = new PlayerLootBoxStore();

    private boolean modsLoaded;
    private SimulatorWorld currentWorld;
    private Map<String, Integer> fakeBalance = new HashMap<>();
    private Map<String, Stat> stats = new HashMap<>();
    private Map<UUID, CustomWorldData> worldDataMap = new HashMap<>();

    protected SimulatorPlayer(UUID id) {
        this.id = id;
    }

    public abstract SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument();

    public Player getPlayer() {
        return Bukkit.getPlayer(id);
    }

    @Override
    public void registerStat(Stat stat) {
        String statName = stat.getName();
        if (stats.containsKey(statName)) {
            throw new IllegalStateException("Stat %s is already registered".formatted(statName));
        }
        stats.put(statName, stat);
    }

    @Override
    public BigNumber getStatValue(String statName) {
        Stat stat = stats.get(statName);
        if (stat == null) {
            throw new IllegalStateException("stat %s not registered".formatted(statName));
        }

        return new BigNumber(1);
    }

    @Override
    public int getRebirth() {
        return rebirth;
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
    public List<Pet> getPets() {
        return pets;
    }

    @Override
    public Optional<Pet> getActivePet() {
        return getPet(activePetId);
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
            BigNumber existingValue = existing.getValue();
            existingValue.add(resource.getValue());
            existingValue.setMin(BigNumber.ZERO);
        } else {
            resources.put(name, resource);
        }
    }

    public Optional<CustomWorldData> getWorldData(UUID worldId) {
        return Optional.ofNullable(worldDataMap.get(worldId));
    }


    public CustomWorldData getOrAddWorldData(UUID worldId) {
        CustomWorldData worldData = worldDataMap.get(worldId);
        if (worldData == null) {
            worldData = new CustomWorldData();
            addWorldData(worldId, worldData);
        }
        return worldData;
    }

    public void addWorldData(UUID worldId, CustomWorldData worldData) {
        worldDataMap.put(worldId, worldData);
    }

}
