package dev.matswuuu.simulator.world;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.world.TeleportToWorldRequirement;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import dev.matswuuu.simulator.world.config.SimulatorWorldDefinition;
import dev.matswuuu.simulator.world.config.WorldConfig;
import dev.matswuuu.simulator.world.provider.WorldEntityProvider;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import dev.matswuuu.world.exception.MalformedTagException;
import dev.matswuuu.world.zone.Cube;
import dev.matswuuu.world.zone.WorldZone;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.map.IMapService;
import ru.cristalix.core.math.V3;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class SimulatorWorldService {

    private final Map<String, SimulatorWorld> worlds = new ConcurrentHashMap<>();
    private final Set<WorldEntityProvider> entityProviders = new HashSet<>();
    private final Plugin plugin;
    private final WorldLoader worldLoader;
    private final ConfigSupplier<WorldConfig> worldConfig;
    @Getter
    private final RequirementService requirementService;

    public SimulatorWorldService(Plugin plugin,
                                 IMapService mapService,
                                 ConfigSupplier<WorldConfig> worldConfig,
                                 RequirementService requirementService) {
        this.plugin = plugin;
        this.requirementService = requirementService;
        this.worldLoader = new WorldLoader(mapService);
        this.worldConfig = worldConfig;
        loadWorlds(worldConfig.get());
        worldConfig.onReload(_ -> assignEntitiesMetadata());
        worldLoader.unloadDefaultWorlds();
    }

    public void setDecorativeBlockService(DecorativeBlockService decorativeBlockService) {
        worldLoader.setDecorativeBlockService(decorativeBlockService);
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
                    .requirements(worldDefinition.getRequirements())
                    .index(index)
                    .teleportY(worldDefinition.getTeleportY())
                    .build();
            worlds.put(id, simulatorWorld);
        });
    }

    public void registerEntityProvider(WorldEntityProvider provider) {
        entityProviders.add(provider);
    }

    public void assignEntitiesMetadata() {
        for (SimulatorWorld simulatorWorld : worlds.values()) {
            SimulatorWorldDefinition worldDefinition = getWorldDefinition(simulatorWorld.getId()).orElseThrow();

            List<? extends WorldEntity> metadata = entityProviders.stream()
                    .flatMap(provider -> provider.getEntities(worldDefinition, simulatorWorld).stream())
                    .toList();
            simulatorWorld.setEntityMetadata(metadata);
        }
    }

    public Optional<SimulatorWorld> getWorld(String id) {
        if (id == null) return Optional.empty();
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

    /**
     * @return the worlds in the order they are listed in the world config
     */
    public Collection<SimulatorWorld> getWorlds() {
        return worlds.values().stream()
                .sorted(Comparator.comparingInt(SimulatorWorld::getIndex))
                .toList();
    }

    public Optional<SimulatorWorldDefinition> getWorldDefinition(String worldId) {
        return worldConfig.get().getWorlds().stream()
                .filter(worldDefinition -> worldDefinition.getId().equals(worldId))
                .findFirst();
    }

    public boolean isAvailable(SimulatorPlayer simulatorPlayer, SimulatorWorld simulatorWorld) {
        return requirementService.areRequirementsCompleted(simulatorWorld, new WorldRequirementContext(simulatorPlayer, simulatorWorld));
    }

    private void processTeleport(SimulatorPlayer simulatorPlayer, SimulatorWorld simulatorWorld) {
        BaseWorld world = simulatorWorld.getMap();
        Location location = world.requirePoint("spawn").getAdjustedLocation();
        simulatorPlayer.getPlayer().teleport(location);
        simulatorPlayer.setCurrentWorld(simulatorWorld);
        requirementService.callListeners(
                simulatorPlayer,
                TeleportToWorldRequirement.class,
                new RequirementListener.Context(Map.of(
                        TeleportToWorldRequirement.WORLD_NAME, simulatorWorld.getId())));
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
        if (isRawValue(location)) {
            return parseRawLocation(maps, location).location();
        }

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

    public static WorldZone requireZone(Iterable<BaseWorld> maps, String zoneName) {
        if (isRawValue(zoneName)) {
            return parseRawLocation(maps, zoneName).zone();
        }

        BaseWorld foundMap = null;
        WorldZone foundZone = null;

        for (BaseWorld map : maps) {
            Optional<WorldZone> zone = map.getZone(zoneName);
            if (zone.isPresent()) {
                if (foundZone != null) {
                    throw new IllegalStateException(
                            "Duplicate zone %s:%s and %s:%s".formatted(foundMap.getId(), zoneName, map.getId(), zoneName));
                }

                foundZone = zone.get();
                foundMap = map;
            }
        }

        if (foundZone != null) return foundZone;

        throw new IllegalStateException("No zone found for %s".formatted(zoneName));
    }

    private static boolean isRawValue(String value) {
        return value != null && value.startsWith("!");
    }

    private static RawLocation parseRawLocation(Iterable<BaseWorld> maps, String rawValue) {
        String[] parts = rawValue.substring(1).trim().split("\\s+");
        if (parts.length < 7) {
            throw new IllegalArgumentException("Malformed raw location: %s".formatted(rawValue));
        }

        String worldId = parts[0];
        BaseWorld map = findMap(maps, worldId)
                .orElseThrow(() -> new IllegalStateException("No world found for raw value: %s".formatted(rawValue)));

        try {
            double x = Double.parseDouble(parts[1]);
            double y = Double.parseDouble(parts[2]);
            double z = Double.parseDouble(parts[3]);
            float yaw = Float.parseFloat(parts[4]);
            float pitch = Float.parseFloat(parts[5]);
            String tag = parts[6];

            World world = map.getWorld();
            Location location = new Location(world, x, y, z, yaw, pitch);
            V3 point = new V3(x, y, z);
            WorldZone zone = new Cube(tag, tag, world, point, point);
            return new RawLocation(location, zone);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Malformed raw location: %s".formatted(rawValue), e);
        }
    }

    private static Optional<BaseWorld> findMap(Iterable<BaseWorld> maps, String worldId) {
        for (BaseWorld map : maps) {
            if (worldId.equals(map.getId())) {
                return Optional.of(map);
            }
        }
        return Optional.empty();
    }

    public WorldZone requireZone(String zoneName) {
        Set<BaseWorld> maps = getWorlds().stream()
                .map(GameWorld::getMap)
                .collect(Collectors.toSet());
        return requireZone(maps, zoneName);
    }

    private record RawLocation(Location location, WorldZone zone) {
    }

}
