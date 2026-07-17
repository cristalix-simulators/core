package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.util.WorldUtils;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import lombok.Data;
import net.minecraft.server.v1_12_R1.*;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

@Data
public class CustomChunkData {

    private final Map<Long, CustomBlockData> blocks = new Long2ObjectOpenHashMap<>();
    private final int x;
    private final int z;

    public CustomChunkData(int x, int z) {
        this.x = x;
        this.z = z;
    }

    public CustomChunkData(long key) {
        this(WorldUtils.getChunkX(key), WorldUtils.getChunkZ(key));
    }

    public long getKey() {
        return WorldUtils.getChunkKey(x, z);
    }

    public Optional<CustomBlockData> getBlock(long key) {
        return Optional.ofNullable(blocks.get(key));
    }

    public CustomBlockData getOrAddBlock(long key,
                                         Function<Long, CustomBlockData> creator) {
        CustomBlockData block = blocks.get(key);
        if (block == null) {
            block = creator.apply(key);
            addBlock(block);
        }
        return block;
    }

    public CustomBlockData getOrAddBlock(long key) {
        return getOrAddBlock(key, CustomBlockData::new);
    }

    public void addBlock(CustomBlockData blockData) {
        blocks.put(blockData.getKey(), blockData);
    }

    public void removeBlock(long key) {
        blocks.remove(key);
    }

    private static ChunkSection cloneSection(int sectionY, ChunkSection section) {
        ChunkSection clone = new ChunkSection(sectionY << 4, false);
        clone.skyLight = new NibbleArray(); // Avoid NPE while writing
        if (section == null) {
            return clone;
        }

        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    clone.setType(x, y, z, section.getType(x, y, z));
                }
            }
        }

        return clone;
    }

    public static Chunk copyChunkWithOverrides(Chunk baseChunk, Collection<CustomBlockData> blocks) {
        Chunk overlay = new Chunk(baseChunk.getWorld(), baseChunk.locX, baseChunk.locZ);
        ChunkSection[] originalSections = baseChunk.getSections();
        ChunkSection[] overlaySections = overlay.getSections();
        System.arraycopy(originalSections, 0, overlaySections, 0, originalSections.length);

        for (CustomBlockData block : blocks) {
            int sectionY = block.getY() >> 4;
            if (sectionY < 0 || sectionY >= overlaySections.length) {
                continue;
            }

            ChunkSection section = overlaySections[sectionY];
            if (section == originalSections[sectionY]) {
                section = cloneSection(sectionY, section);
                overlaySections[sectionY] = section;
            }

            IBlockData data = Block.getByCombinedId(
                    (block.getTypeId() & 0xFFF) | ((block.getData() & 0xF) << 12));
            section.setType(block.getX() & 15, block.getY() & 15, block.getZ() & 15, data);
        }

        return overlay;
    }

    public Chunk copyChunkWithOverrides(Chunk baseChunk) {
        return copyChunkWithOverrides(baseChunk, blocks.values());
    }

}
