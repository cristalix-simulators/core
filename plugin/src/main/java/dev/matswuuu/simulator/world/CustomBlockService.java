package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.util.PlayerUtils;
import dev.matswuuu.simulator.util.WorldUtils;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Runtime toggle for per-player fake blocks.
 *
 * <p>Fake blocks live in {@link SimulatorPlayer#getWorldData(UUID)} and reach the client
 * through two paths: {@link WorldLoader} rewrites chunk packets and single block-change
 * corrections for the stored overrides, while live updates go through
 * {@link PlayerUtils#sendBlockChanges(Player, World, Collection)}.
 *
 * <p>Enabling stores a copy of the given block and pushes it when the player is in that
 * world. Disabling drops the stored override and pushes the real world block back, so
 * the next chunk send and the next server correction both agree with what the client
 * already shows. State changed while the player is offline or in another world is still
 * stored and is delivered by the chunk interceptor on the next chunk load.
 *
 * <p>Must be called from the main thread: Bukkit world reads and packet sends are not
 * thread-safe, and {@link SimulatorPlayer} world data is a plain {@link java.util.HashMap}.
 */
@Slf4j
public class CustomBlockService {

    private DecorativeBlockService decorativeBlockService;

    public void setDecorativeBlockService(DecorativeBlockService decorativeBlockService) {
        this.decorativeBlockService = decorativeBlockService;
    }

    public void enableBlock(SimulatorPlayer player, UUID worldId, CustomBlockData block) {
        enableBlocks(player, worldId, List.of(block));
    }

    public void enableBlocks(SimulatorPlayer player, UUID worldId, Collection<CustomBlockData> blocks) {
        if (blocks == null || blocks.isEmpty()) {
            return;
        }

        CustomWorldData worldData = player.getOrAddWorldData(worldId);
        List<CustomBlockData> stored = new ArrayList<>(blocks.size());
        for (CustomBlockData block : blocks) {
            CustomBlockData copy = new CustomBlockData(block);
            worldData.addBlock(copy);
            stored.add(copy);
        }

        log.info("Enabled custom blocks. playerId={}, worldId={}, count={}",
                player.getId(), worldId, stored.size());
        flush(player, worldId, stored);
    }

    public boolean disableBlock(SimulatorPlayer player, UUID worldId, long blockKey) {
        return disableBlocks(player, worldId, List.of(blockKey)) > 0;
    }

    public int disableBlocks(SimulatorPlayer player, UUID worldId, Collection<Long> blockKeys) {
        if (blockKeys == null || blockKeys.isEmpty()) {
            return 0;
        }

        CustomWorldData worldData = player.getWorldData(worldId).orElse(null);
        if (worldData == null) {
            return 0;
        }

        List<CustomBlockData> removed = new ArrayList<>(blockKeys.size());
        for (long blockKey : blockKeys) {
            worldData.getBlock(blockKey).ifPresent(block -> {
                worldData.removeBlock(blockKey);
                removed.add(block);
            });
        }
        if (removed.isEmpty()) {
            return 0;
        }

        log.info("Disabled custom blocks. playerId={}, worldId={}, count={}",
                player.getId(), worldId, removed.size());
        flushRealBlocks(player, worldId, removed);
        return removed.size();
    }

    public boolean isEnabled(SimulatorPlayer player, UUID worldId, long blockKey) {
        return player.getWorldData(worldId)
                .flatMap(worldData -> worldData.getBlock(blockKey))
                .isPresent();
    }

    public void resendWorld(SimulatorPlayer player, UUID worldId) {
        CustomWorldData worldData = player.getWorldData(worldId).orElse(null);
        if (worldData == null) {
            return;
        }

        List<CustomBlockData> blocks = worldData.getChunks().values().stream()
                .flatMap(chunk -> chunk.getBlocks().values().stream())
                .map(CustomBlockData::new)
                .toList();
        if (blocks.isEmpty()) {
            return;
        }

        log.info("Resent custom blocks. playerId={}, worldId={}, count={}",
                player.getId(), worldId, blocks.size());
        flush(player, worldId, blocks);
    }

    public int clearWorld(SimulatorPlayer player, UUID worldId) {
        CustomWorldData worldData = player.getWorldData(worldId).orElse(null);
        if (worldData == null) {
            return 0;
        }

        List<CustomBlockData> removed = worldData.getChunks().values().stream()
                .flatMap(chunk -> chunk.getBlocks().values().stream())
                .toList();
        if (removed.isEmpty()) {
            return 0;
        }

        List<Long> keys = removed.stream().map(CustomBlockData::getKey).toList();
        return disableBlocks(player, worldId, keys);
    }

    private void flush(SimulatorPlayer player, UUID worldId, Collection<CustomBlockData> blocks) {
        Player bukkitPlayer = player.getPlayer();
        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return;
        }
        if (!bukkitPlayer.getWorld().getUID().equals(worldId)) {
            return;
        }

        World world = bukkitPlayer.getWorld();
        PlayerUtils.sendBlockChanges(bukkitPlayer, world, blocks);
    }

    @SuppressWarnings("deprecation")
    private void flushRealBlocks(SimulatorPlayer player, UUID worldId, Collection<CustomBlockData> removed) {
        Player bukkitPlayer = player.getPlayer();
        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return;
        }
        if (!bukkitPlayer.getWorld().getUID().equals(worldId)) {
            return;
        }

        World world = Bukkit.getWorld(worldId);
        if (world == null) {
            return;
        }

        List<CustomBlockData> realBlocks = new ArrayList<>(removed.size());
        for (CustomBlockData block : removed) {
            Block real = world.getBlockAt(block.getX(), block.getY(), block.getZ());
            CustomBlockData restored = new CustomBlockData(
                    block.getX(),
                    block.getY(),
                    block.getZ(),
                    real.getTypeId(),
                    real.getData());
            // The override is gone, so the category filter applies again: a hiding
            // player must keep seeing air instead of the real decorative block.
            if (decorativeBlockService != null) {
                restored = decorativeBlockService.applyHideOnRestore(player, restored);
            }
            realBlocks.add(restored);
        }

        PlayerUtils.sendBlockChanges(bukkitPlayer, world, realBlocks);
    }

}
