package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.WorldUtils;
import dev.matswuuu.simulator.world.config.AbstractWorldDefinition;
import dev.matswuuu.simulator.world.config.MapProperties;
import dev.matswuuu.simulator.world.config.SimulatorWorldDefinition;
import dev.matswuuu.simulator.world.config.WorldConfig;
import dev.matswuuu.world.BaseWorld;
import net.minecraft.server.v1_12_R1.BlockPosition;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import net.minecraft.server.v1_12_R1.PacketPlayOutBlockChange;
import net.minecraft.server.v1_12_R1.PacketPlayOutMapChunk;
import org.apache.commons.lang3.function.TriConsumer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import ru.cristalix.core.map.IMapService;
import ru.cristalix.core.map.MapListDataItem;
import ru.cristalix.core.map.MapVersion;
import ru.cristalix.core.tinyprotocol.ProtocolInjector;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.IntStream;

public class WorldLoader {

    private final IMapService mapService;

    public WorldLoader(IMapService mapService) {
        this.mapService = mapService;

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
    }

    public void unloadDefaultWorlds() {
        WorldUtils.disableWorld("world");
        WorldUtils.unloadWorld("world_nether", false);
        WorldUtils.unloadWorld("world_the_end", false);
    }

    public CompletableFuture<BaseWorld> loadMap(MapProperties map) {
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

    public <T extends AbstractWorldDefinition> void loadWorlds(List<T> worlds,
                                                               TriConsumer<Integer, BaseWorld, T> consumer) {
        CompletableFuture<?>[] futures = IntStream.range(0, worlds.size())
                .mapToObj(i -> {
                    T worldDefinition = worlds.get(i);
                    return loadMap(worldDefinition.getMap()).thenAcceptAsync(map -> {
                        initializeWorld(map, worldDefinition);
                        consumer.accept(i, map, worldDefinition);
                    }, MinecraftServer.SERVER::postToMainThread);
                })
                .toArray(CompletableFuture[]::new);
        CompletableFuture.allOf(futures).join();
    }

    public void initializeWorld(BaseWorld map, AbstractWorldDefinition worldDefinition) {
        World world = map.getWorld();
        var nmsWorld = WorldUtils.getNMSWorld(world);

        if (worldDefinition.getConstantTime() != SimulatorWorld.NO_CONSTANT_TIME) {
            world.setGameRuleValue("doDaylightCycle", "false");
            world.setTime(worldDefinition.getConstantTime());
        }

        nmsWorld.chunkInterceptor = (chunk, flags, entityPlayer) -> {
            Player player = entityPlayer.getBukkitEntity();
            CustomWorldHolder customWorldHolder = player.getBungeePlayer();

            UUID worldId = chunk.getWorld().getWorld().getUID();
            Optional<CustomWorldData> worldData = customWorldHolder.getWorldData(worldId);
            if (worldData.isEmpty()) {
                return new PacketPlayOutMapChunk(chunk, flags);
            }

            long chunkKey = WorldUtils.getChunkKey(chunk.locX, chunk.locZ);
            return worldData.get()
                    .getChunk(chunkKey)
                    .map(data -> new PacketPlayOutMapChunk(data.copyChunkWithOverrides(chunk), flags))
                    .orElseGet(() -> new PacketPlayOutMapChunk(chunk, flags));
        };
    }

}
