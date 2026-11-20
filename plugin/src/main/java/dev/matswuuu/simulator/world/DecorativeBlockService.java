package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.settings.UpdateSettingsHandler;
import dev.matswuuu.simulator.util.CooldownUtils;
import dev.matswuuu.simulator.util.PlayerUtils;
import dev.matswuuu.simulator.util.WorldUtils;
import dev.matswuuu.simulator.world.config.DecorativeBlockConfig;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.Block;
import net.minecraft.server.v1_12_R1.Blocks;
import net.minecraft.server.v1_12_R1.Chunk;
import net.minecraft.server.v1_12_R1.ChunkSection;
import net.minecraft.server.v1_12_R1.IBlockData;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Per-player hiding of decorative blocks listed in {@link DecorativeBlockConfig}.
 *
 * <p>Hiding is a view filter, not stored state: {@link WorldLoader} applies it to every
 * chunk packet and every block-change correction after the explicit {@link CustomWorldData}
 * overrides, so an ore or any other fake block always wins over the category filter.
 * Toggling the setting re-pushes the chunks the client already holds; fresh chunk loads
 * pick the live setting up on their own.
 *
 * <p>Hiding is visual only. Collision, mining and every other server-side state stay
 * untouched, exactly like hidden players stay tangible.
 *
 * <p>Must be called from the main thread: Bukkit world reads and packet sends are not
 * thread-safe, same as every other {@link UpdateSettingsHandler}.
 */
@Slf4j
public class DecorativeBlockService implements UpdateSettingsHandler<SimulatorPlayer, SimulatorPlayerSettings> {

    private static final int AIR_TYPE_ID = 0;
    private static final IBlockData AIR_DATA = Blocks.AIR.getBlockData();
    private static final long TOGGLE_COOLDOWN_SECONDS = 10;

    private final ConfigSupplier<DecorativeBlockConfig> config;

    public DecorativeBlockService(ConfigSupplier<DecorativeBlockConfig> config) {
        this.config = config;
    }

    public boolean isHiding(SimulatorPlayer player) {
        if (player == null) {
            return false;
        }
        SimulatorPlayerSettings settings = player.getSettings();
        return settings != null && settings.isHideDecorativeBlocks();
    }

    public Chunk filterChunk(CustomWorldHolder holder, Chunk chunk) {
        if (!(holder instanceof SimulatorPlayer player) || !isHiding(player)) {
            return chunk;
        }
        Set<Integer> hidden = config.get().getBlockIds();
        if (hidden == null || hidden.isEmpty()) {
            return chunk;
        }

        CustomWorldData worldData = player
                .getWorldData(chunk.getWorld().getWorld().getUID())
                .orElse(null);
        List<CustomBlockData> hiddenBlocks = collectHidden(chunk, worldData, buildTable(hidden));
        if (hiddenBlocks.isEmpty()) {
            return chunk;
        }
        return CustomChunkData.copyChunkWithOverrides(chunk, hiddenBlocks);
    }

    public IBlockData maybeHide(CustomWorldHolder holder, IBlockData current) {
        if (current == null) {
            return null;
        }
        if (!(holder instanceof SimulatorPlayer player) || !isHiding(player)) {
            return current;
        }
        Set<Integer> hidden = config.get().getBlockIds();
        if (hidden == null || hidden.isEmpty()) {
            return current;
        }
        if (!hidden.contains(Block.getId(current.getBlock()))) {
            return current;
        }
        return AIR_DATA;
    }

    /**
     * Maps a restored real block onto what the player must see: air when the player
     * hides this block id, the real block otherwise. Used when a {@link CustomBlockService}
     * override is dropped, because the override is gone and the category filter applies again.
     */
    public CustomBlockData applyHideOnRestore(SimulatorPlayer player, CustomBlockData realBlock) {
        if (!isHiding(player)) {
            return realBlock;
        }
        Set<Integer> hidden = config.get().getBlockIds();
        if (hidden != null && hidden.contains(realBlock.getTypeId())) {
            return new CustomBlockData(
                    realBlock.getX(), realBlock.getY(), realBlock.getZ(), AIR_TYPE_ID, (byte) 0);
        }
        return realBlock;
    }

    @Override
    public boolean shouldUpdate(SimulatorPlayer simulatorPlayer,
                                SimulatorPlayerSettings oldSettings,
                                SimulatorPlayerSettings currentSettings) {
        return oldSettings.isHideDecorativeBlocks() != currentSettings.isHideDecorativeBlocks();
    }

    @Override
    public void onUpdate(SimulatorPlayer simulatorPlayer, SimulatorPlayerSettings settings) {
        boolean hide = settings.isHideDecorativeBlocks();
        if (simulatorPlayer.isDecorativeBlocksHidden() == hide) {
            return;
        }
        // The settings object is already installed on the player by PlayerSettingsService,
        // so a rejected toggle is reverted in place: the ref-settings broadcast that follows
        // carries the old value back and the client snaps the toggle back with it.
        if (CooldownUtils.isOnCooldown(cooldownKey(simulatorPlayer))) {
            settings.setHideDecorativeBlocks(simulatorPlayer.isDecorativeBlocksHidden());
            NotificationService.send(simulatorPlayer, SimulatorI18n.WORLD_DECORATIVE_BLOCKS_COOLDOWN);
            return;
        }
        simulatorPlayer.setDecorativeBlocksHidden(hide);
        CooldownUtils.setOnCooldown(cooldownKey(simulatorPlayer), TOGGLE_COOLDOWN_SECONDS, TimeUnit.SECONDS);
        pushUpdate(simulatorPlayer, hide);
        log.info("Updated decorative blocks. playerId={}, hide={}", simulatorPlayer.getId(), hide);
    }

    private static String cooldownKey(SimulatorPlayer player) {
        return "decorative-blocks:" + player.getId();
    }

    private void pushUpdate(SimulatorPlayer player, boolean hide) {
        Player bukkitPlayer = player.getPlayer();
        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return;
        }

        Set<Integer> hidden = config.get().getBlockIds();
        if (hidden == null || hidden.isEmpty()) {
            return;
        }
        boolean[] table = buildTable(hidden);

        World world = bukkitPlayer.getWorld();
        UUID worldId = world.getUID();
        CustomWorldData worldData = player.getWorldData(worldId).orElse(null);
        net.minecraft.server.v1_12_R1.World nmsWorld = WorldUtils.getNMSWorld(world);

        int radius = Math.max(config.get().getRefreshRadiusChunks(), 1);
        int centerX = bukkitPlayer.getLocation().getBlockX() >> 4;
        int centerZ = bukkitPlayer.getLocation().getBlockZ() >> 4;

        List<CustomBlockData> blocks = new ArrayList<>();
        for (int x = centerX - radius; x <= centerX + radius; x++) {
            for (int z = centerZ - radius; z <= centerZ + radius; z++) {
                if (!world.isChunkLoaded(x, z)) {
                    continue;
                }
                Chunk chunk = nmsWorld.getChunkAt(x, z);
                if (hide) {
                    blocks.addAll(collectHidden(chunk, worldData, table));
                } else {
                    blocks.addAll(collectReal(chunk, worldData, table, world));
                }
            }
        }

        if (!blocks.isEmpty()) {
            PlayerUtils.sendBlockChanges(bukkitPlayer, world, blocks);
        }
    }

    private static List<CustomBlockData> collectHidden(Chunk chunk,
                                                       CustomWorldData worldData,
                                                       boolean[] table) {
        List<CustomBlockData> result = new ArrayList<>();
        ChunkSection[] sections = chunk.getSections();
        for (int s = 0; s < sections.length; s++) {
            ChunkSection section = sections[s];
            if (section == null) {
                continue;
            }
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = 0; y < 16; y++) {
                        int id = Block.getId(section.getType(x, y, z).getBlock());
                        if (id < 0 || id >= table.length || !table[id]) {
                            continue;
                        }
                        int blockX = (chunk.locX << 4) + x;
                        int blockY = (s << 4) + y;
                        int blockZ = (chunk.locZ << 4) + z;
                        if (worldData != null
                                && worldData.getBlock(WorldUtils.getBlockKey(blockX, blockY, blockZ)).isPresent()) {
                            continue;
                        }
                        result.add(new CustomBlockData(blockX, blockY, blockZ, AIR_TYPE_ID, (byte) 0));
                    }
                }
            }
        }
        return result;
    }

    @SuppressWarnings("deprecation")
    private static List<CustomBlockData> collectReal(Chunk chunk,
                                                     CustomWorldData worldData,
                                                     boolean[] table,
                                                     World world) {
        List<CustomBlockData> result = new ArrayList<>();
        ChunkSection[] sections = chunk.getSections();
        for (int s = 0; s < sections.length; s++) {
            ChunkSection section = sections[s];
            if (section == null) {
                continue;
            }
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = 0; y < 16; y++) {
                        int id = Block.getId(section.getType(x, y, z).getBlock());
                        if (id < 0 || id >= table.length || !table[id]) {
                            continue;
                        }
                        int blockX = (chunk.locX << 4) + x;
                        int blockY = (s << 4) + y;
                        int blockZ = (chunk.locZ << 4) + z;
                        if (worldData != null
                                && worldData.getBlock(WorldUtils.getBlockKey(blockX, blockY, blockZ)).isPresent()) {
                            continue;
                        }
                        org.bukkit.block.Block real = world.getBlockAt(blockX, blockY, blockZ);
                        result.add(new CustomBlockData(blockX, blockY, blockZ, real.getTypeId(), real.getData()));
                    }
                }
            }
        }
        return result;
    }

    private static boolean[] buildTable(Set<Integer> hidden) {
        int max = hidden.stream()
                .filter(id -> id >= 0)
                .mapToInt(Integer::intValue)
                .max()
                .orElse(-1);
        boolean[] table = new boolean[Math.max(max + 1, 1)];
        for (int id : hidden) {
            if (id >= 0 && id < table.length) {
                table[id] = true;
            }
        }
        return table;
    }
}
