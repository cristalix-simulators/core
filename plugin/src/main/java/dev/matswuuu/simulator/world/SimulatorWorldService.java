package dev.matswuuu.simulator.world;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.world.config.SimulatorWorldDefinition;
import dev.matswuuu.simulator.world.config.WorldConfig;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import dev.matswuuu.world.exception.MalformedTagException;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.map.IMapService;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class SimulatorWorldService {

    private final Map<String, SimulatorWorld> worlds = new ConcurrentHashMap<>();
    private final Plugin plugin;
    private final WorldLoader worldLoader;
    private final ConfigSupplier<WorldConfig> worldConfig;

    public SimulatorWorldService(Plugin plugin,
                                 IMapService mapService,
                                 ConfigSupplier<WorldConfig> worldConfig) {
        this.plugin = plugin;
        this.worldLoader = new WorldLoader(mapService);
        this.worldConfig = worldConfig;
        loadWorlds(worldConfig.get());
        worldLoader.unloadDefaultWorlds();
    }

    private void loadWorlds(WorldConfig worldConfig) {
        worldLoader.loadWorlds(worldConfig.getWorlds(), (index, map, worldDefinition) -> {
            String id = worldDefinition.getId();
            String displayName = worldDefinition.getDisplayName();
            SimulatorWorld simulatorWorld = SimulatorWorld.builder()
                    .id(id)
                    .displayName(displayName)
                    .description(worldDefinition.getDescription())
                    .previewTexture(worldDefinition.getPreviewTexture())
                    .map(map)
                    .constantTime(worldDefinition.getConstantTime())
                    .index(index)
                    .build();
            worlds.put(id, simulatorWorld);
        });
    }

    public Optional<SimulatorWorld> getWorld(String id) {
        return Optional.ofNullable(worlds.get(id));
    }

    public Optional<SimulatorWorld> getWorld(World world) {
        return worlds.values().stream()
                .filter(simulatorWorld -> simulatorWorld.getMap().getWorld().equals(world))
                .findFirst();
    }

    public SimulatorWorld requireWorld(String worldId) {
        return getWorld(worldId)
                .orElseThrow(() -> new IllegalStateException("No world found for %s".formatted(worldId)));
    }

    public SimulatorWorld requireWorld(World world) {
        return getWorld(world)
                .orElseThrow(() -> new IllegalStateException("No world found for %s".formatted(world.getName())));
    }

    public SimulatorWorld getStartingWorld() {
        return getWorld(worldConfig.get().getStartingWorldId())
                .orElseThrow(() -> new IllegalStateException("Starting world is missing"));
    }

    public Collection<SimulatorWorld> getWorlds() {
        return Collections.unmodifiableCollection(worlds.values());
    }

    public boolean isAvailable(SimulatorPlayer simulatorPlayer, SimulatorWorld simulatorWorld) {
        return true;
    }

    private void processTeleport(SimulatorPlayer simulatorPlayer, SimulatorWorld simulatorWorld) {
        BaseWorld world = simulatorWorld.getMap();
        Location location = world.requirePoint("spawn").getAdjustedLocation();
        simulatorPlayer.getPlayer().teleport(location);
        simulatorPlayer.setCurrentWorld(simulatorWorld);
    }

    public void teleport(SimulatorPlayer simulatorPlayer,
                         SimulatorWorld simulatorWorld,
                         int ticksDelay) {
        if (ticksDelay > 0) {
            Bukkit.getScheduler().scheduleSyncDelayedTask(plugin,
                    () -> processTeleport(simulatorPlayer, simulatorWorld), ticksDelay);
        } else {
            processTeleport(simulatorPlayer, simulatorWorld);
        }
    }

    public void teleport(SimulatorPlayer simulatorPlayer,
                         SimulatorWorld simulatorWorld) {
        teleport(simulatorPlayer, simulatorWorld, 0);
    }

    public static Location requireLocation(Iterable<BaseWorld> maps, String location) {
        BaseWorld foundMap = null;
        WorldPoint foundPoint = null;

        for (BaseWorld map : maps) {
            Optional<WorldPoint> worldPoint = map.getPoint(location);
            if (worldPoint.isPresent()) {
                if (foundPoint != null) {
                    throw new IllegalStateException(
                            "Duplicate point %s:%s and %s:%s".formatted(foundMap.getId(), foundPoint, map.getId(), worldPoint.get()));
                }

                foundPoint = worldPoint.get();
                foundMap = map;
            }
        }

        if (foundPoint != null) {
            try {
                return foundPoint.getAdjustedLocation();
            } catch (MalformedTagException e) {
                throw new IllegalStateException("Malformed tag for: %s:%s".formatted(foundMap.getId(), foundPoint.getLocation()), e);
            }
        }

        throw new IllegalStateException("No location found for %s".formatted(location));
    }

    public Location requireLocation(String location) {
        Set<BaseWorld> maps = getWorlds().stream()
                .map(GameWorld::getMap)
                .collect(Collectors.toSet());
        return requireLocation(maps, location);
    }

}
