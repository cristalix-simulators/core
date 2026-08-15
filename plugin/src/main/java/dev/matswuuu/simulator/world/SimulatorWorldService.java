package dev.matswuuu.simulator.world;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.WorldUtils;
import dev.matswuuu.simulator.world.config.MapProperties;
import dev.matswuuu.simulator.world.config.SimulatorWorldDefinition;
import dev.matswuuu.simulator.world.config.WorldConfig;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import dev.matswuuu.world.exception.MalformedTagException;
import jakarta.validation.constraints.NotNull;
import net.minecraft.server.v1_12_R1.BlockPosition;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import net.minecraft.server.v1_12_R1.PacketPlayOutBlockChange;
import net.minecraft.server.v1_12_R1.PacketPlayOutMapChunk;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.map.IMapService;
import ru.cristalix.core.map.MapListDataItem;
import ru.cristalix.core.map.MapVersion;
import ru.cristalix.core.tinyprotocol.ProtocolInjector;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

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

        ProtocolInjector.getInstance().register(PacketPlayOutBlockChange.class, event -> {
            Player player = event.getPlayer();
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
            UUID worldId = player.getWorld().getUID();
            Optional<CustomWorldData> worldData = simulatorPlayer.getWorldData(worldId);
            if (worldData.isEmpty()) {
                return;
            }

            var packet = event.getPacket();
            BlockPosition pos = BlockPosition.fromLong(packet.positionKey);
            long chunkKey = WorldUtils.getChunkKeyByBlock(pos.getX(), pos.getZ());
            worldData.get()
                    .getChunk(chunkKey)
                    .map(chunk -> chunk.getBlock(WorldUtils.getBlockKey(pos)))
                    .ifPresent(_ -> event.setCancelled(true));
        }, 0);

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
        List<MapVersion> versions = mapListDataItem.getVersions();
        if (versions.isEmpty() || versions.size() < version) {
            throw new IllegalStateException("No map revision %d found for %s:%s".formatted(version, map.getGroup(), map.getName()));
        }

        MapVersion mapVersion = version == MapProperties.LATEST_VERSION
                ? versions.getLast() : versions.get(version);
        return BaseWorld.load(mapService, mapVersion);
    }

    private void loadWorlds(WorldConfig worldConfig) {
        List<SimulatorWorldDefinition> worlds = worldConfig.getWorlds();
        CompletableFuture<?>[] futures = IntStream.range(0, worlds.size())
                .mapToObj(i -> {
                    SimulatorWorldDefinition worldDefinition = worlds.get(i);
                    return loadMap(worldDefinition.getMap())
                            .thenAcceptAsync(world -> loadWorld(i, worldDefinition, world), MinecraftServer.SERVER::postToMainThread);
                })
                .toArray(CompletableFuture[]::new);
        CompletableFuture.allOf(futures).join();
    }

    private void loadWorld(int index,
                           SimulatorWorldDefinition worldDefinition,
                           BaseWorld map) {
        World world = map.getWorld();
        var nmsWorld = WorldUtils.getNMSWorld(world);

        if (worldDefinition.getConstantTime() != SimulatorWorld.NO_CONSTANT_TIME) {
            world.setGameRuleValue("doDaylightCycle", "false");
            world.setTime(worldDefinition.getConstantTime());
        }

        nmsWorld.chunkInterceptor = (chunk, flags, entityPlayer) -> {
            Player player = entityPlayer.getBukkitEntity();
            SimulatorPlayer simulatorPlayer = player.getBungeePlayer();

            UUID worldId = chunk.getWorld().getWorld().getUID();
            Optional<CustomWorldData> worldData = simulatorPlayer.getWorldData(worldId);
            if (worldData.isEmpty()) {
                return new PacketPlayOutMapChunk(chunk, flags);
            }

            long chunkKey = WorldUtils.getChunkKey(chunk.locX, chunk.locZ);
            return worldData.get()
                    .getChunk(chunkKey)
                    .map(data -> new PacketPlayOutMapChunk(data.copyChunkWithOverrides(chunk), flags))
                    .orElseGet(() -> new PacketPlayOutMapChunk(chunk, flags));
        };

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

    public Location requireLocation(String location) {
        WorldPoint foundPoint = null;

        for (SimulatorWorld world : getWorlds()) {
            BaseWorld map = world.getMap();
            Optional<WorldPoint> worldPoint = map.getPoint(location);
            if (worldPoint.isPresent()) {
                if (foundPoint != null) {
                    String firstId = getWorld(foundPoint.getWorld()).map(SimulatorWorld::getId).orElse(null);
                    String secondId = world.getId();
                    throw new IllegalStateException(
                            "Duplicate point %s:%s and %s:%s".formatted(firstId, foundPoint, secondId, worldPoint.get()));
                }
                foundPoint = worldPoint.get();
            }
        }

        if (foundPoint != null) {
            try {
                return foundPoint.getAdjustedLocation();
            } catch (MalformedTagException e) {
                String worldId = getWorld(foundPoint.getWorld()).map(SimulatorWorld::getId).orElse(null);
                throw new IllegalStateException("Malformed tag for: %s:%s".formatted(worldId, foundPoint.getLocation()), e);
            }
        }

        throw new IllegalStateException("No location found for %s".formatted(location));
    }

}
