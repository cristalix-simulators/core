package dev.matswuuu.simulator.world;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.WorldUtils;
import dev.matswuuu.simulator.world.config.MapProperties;
import dev.matswuuu.simulator.world.config.WorldConfig;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.map.IMapService;
import ru.cristalix.core.map.MapListDataItem;
import ru.cristalix.core.map.MapVersion;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class SimulatorWorldService {

    private final Map<String, SimulatorWorld> worlds = new ConcurrentHashMap<>();
    private final Plugin plugin;
    private final IMapService mapService;
    private final ConfigSupplier<WorldConfig> worldConfig;

    public SimulatorWorldService(Plugin plugin,
                                 IMapService mapService,
                                 ConfigSupplier<WorldConfig> worldConfig) {
        this.plugin = plugin;
        this.mapService = mapService;
        this.worldConfig = worldConfig;
        loadWorlds(worldConfig.get());

        WorldUtils.disableWorld("world");
        unloadWorld("world_nether");
        unloadWorld("world_the_end");
    }

    private void unloadWorld(String worldName) {
        World world = Bukkit.getWorld(worldName);
        if (world != null) {
            WorldUtils.unloadWorld(worldName, false);
        }
    }

    private CompletableFuture<BaseWorld> loadMap(MapProperties map) {
        MapListDataItem mapListDataItem = mapService.getAllMapsByGameTypeAndMapName(map.getGroup(), map.getName())
                .orElseThrow(() -> new IllegalStateException("No map found for %s:%s".formatted(map.getGroup(), map.getName())));
        int version = map.getVersion();
        MapVersion mapVersion = version == MapProperties.LATEST_VERSION
                ? mapListDataItem.getLatest() : mapListDataItem.getVersions().get(version);
        return BaseWorld.load(mapService, mapVersion);
    }

    private void loadWorlds(WorldConfig worldConfig) {
        CompletableFuture<?>[] futures = worldConfig.getWorlds().stream()
                .map(worldDefinition ->
                    loadMap(worldDefinition.getMap())
                            .thenAcceptAsync(world -> {
                                String id = worldDefinition.getId();
                                String displayName = worldDefinition.getDisplayName();
                                SimulatorWorld simulatorWorld = new SimulatorWorld(id, displayName, world);
                                worlds.put(id, simulatorWorld);
                            }, MinecraftServer.SERVER::postToMainThread)
                )
                .toArray(CompletableFuture[]::new);
        CompletableFuture.allOf(futures).join();
    }

    public Optional<SimulatorWorld> getWorld(String id) {
        return Optional.ofNullable(worlds.get(id));
    }

    public Optional<SimulatorWorld> getWorld(World world) {
        return worlds.values().stream()
                .filter(simulatorWorld -> simulatorWorld.getMap().getWorld().equals(world))
                .findFirst();
    }

    public SimulatorWorld getStartingWorld() {
        return getWorld(worldConfig.get().getStartingWorldId())
                .orElseThrow(() -> new IllegalStateException("Starting world is missing"));
    }

    public Collection<SimulatorWorld> getWorlds() {
        return Collections.unmodifiableCollection(worlds.values());
    }

    public void teleport(SimulatorPlayer simulatorPlayer,
                         SimulatorWorld simulatorWorld,
                         int ticksDelay) {
        BaseWorld world = simulatorWorld.getMap();
        Location location = world.requirePoint("spawn").getAdjustedLocation();
        Player player = simulatorPlayer.getPlayer();
        if (ticksDelay > 0) {
            Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, () -> player.teleport(location), ticksDelay);
        } else {
            player.teleport(location);
        }
    }

    public void teleport(SimulatorPlayer simulatorPlayer,
                         SimulatorWorld simulatorWorld) {
        teleport(simulatorPlayer, simulatorWorld, 0);
    }

    public Location requireLocation(String location) {
        WorldPoint foundPoint = null;

        for (SimulatorWorld world : getWorlds()) {
            BaseWorld map = world.getMap();
            Optional<WorldPoint> worldPoint = map.getPoint(location);
            if (worldPoint.isPresent()) {
                if (foundPoint != null) {
                    throw new IllegalStateException(
                            "Duplicate point %s and %s:%s".formatted(foundPoint, world.getId(), worldPoint));
                }
                foundPoint = worldPoint.get();
            }
        }

        if (foundPoint != null) {
            return foundPoint.getAdjustedLocation();
        }

        throw new IllegalStateException("No location found for %s".formatted(location));
    }

}
