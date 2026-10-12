package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.util.WorldUtils;
import dev.matswuuu.simulator.world.config.AbstractWorldDefinition;
import dev.matswuuu.simulator.world.config.MapProperties;
import dev.matswuuu.world.BaseWorld;
import net.minecraft.server.v1_12_R1.BlockPosition;
import net.minecraft.server.v1_12_R1.IBlockData;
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
import java.util.stream.IntStream;

public class WorldLoader {

    private final IMapService mapService;
    private DecorativeBlockService decorativeBlockService;

    public WorldLoader(IMapService mapService) {
        this.mapService = mapService;

        // A block change packet is the only way this server corrects the client's own block state,
        // and it leans on them everywhere: PlayerConnection resends the clicked block after every
        // right click and the block next to it on failure, resends the mined block when the dig is
        // stopped or aborted, and PlayerInteractManager resends it whenever a break or an interact
        // is denied. Cancelling the packet here therefore does not just hide a fake block - it
        // denies the client the correction it needs, so a crack overlay started on the fake block
        // never clears and an interactable block never settles. Those are the visual breaks and
        // the trapdoors that behaved as though the events had not been cancelled at all.
        //
        // Letting the packet through unsuppressed is not the alternative either: the resends are
        // built from the real world, so they would report the real block and undo the fake one.
        // Rewriting the state in place is what makes both true at once - the correction is
        // delivered and it carries the state the client was already showing.
        ProtocolInjector.getInstance().register(PacketPlayOutBlockChange.class, event -> {
            Player player = event.getPlayer();
            CustomWorldHolder worldHolder = player.getBungeePlayer();
            PacketPlayOutBlockChange packet = event.getPacket();

            boolean overridden = false;
            if (worldHolder != null) {
                UUID worldId = player.getWorld().getUID();
                Optional<CustomWorldData> worldData = worldHolder.getWorldData(worldId);
                if (worldData.isPresent()) {
                    BlockPosition pos = BlockPosition.fromLong(packet.positionKey);
                    Optional<IBlockData> override = worldData.get()
                            .getBlock(WorldUtils.getBlockKey(pos))
                            .map(CustomBlockData::getBlockData);
                    if (override.isPresent()) {
                        packet.block = override.get();
                        overridden = true;
                    }
                }
            }

            // An explicit fake block always wins. Everything else a hiding player sees
            // as air must stay air, or every interact would pop one decorative block back.
            if (!overridden && decorativeBlockService != null && worldHolder != null) {
                packet.block = decorativeBlockService.maybeHide(worldHolder, packet.block);
            }
        }, 0);
    }

    public void setDecorativeBlockService(DecorativeBlockService decorativeBlockService) {
        this.decorativeBlockService = decorativeBlockService;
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
            if (customWorldHolder == null) {
                return new PacketPlayOutMapChunk(chunk, flags);
            }

            UUID worldId = chunk.getWorld().getWorld().getUID();
            Optional<CustomWorldData> worldData = customWorldHolder.getWorldData(worldId);
            net.minecraft.server.v1_12_R1.Chunk toSend = chunk;
            if (worldData.isPresent()) {
                long chunkKey = WorldUtils.getChunkKey(chunk.locX, chunk.locZ);
                Optional<CustomChunkData> chunkData = worldData.get().getChunk(chunkKey);
                if (chunkData.isPresent()) {
                    toSend = chunkData.get().copyChunkWithOverrides(chunk);
                }
            }

            if (decorativeBlockService != null) {
                toSend = decorativeBlockService.filterChunk(customWorldHolder, toSend);
            }
            return new PacketPlayOutMapChunk(toSend, flags);
        };
    }

}
