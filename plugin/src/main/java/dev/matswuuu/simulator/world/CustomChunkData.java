package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.util.WorldUtils;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import lombok.Data;
import net.minecraft.server.v1_12_R1.*;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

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

        // A fresh Chunk starts every field but sections empty, and PacketPlayOutMapChunk reads two
        // of those off the chunk it is handed: the biome index goes straight into the chunk payload,
        // and the tile entity map becomes both the block entity NBT array and the follow up packets.
        // A single fake block in a chunk would therefore have dropped every real chest, sign, hopper,
        // door and trapdoor beside it, and left a chunk whose biomes are all 255 - which is how a
        // custom block ended up breaking the interactive blocks next to it.
        System.arraycopy(baseChunk.getBiomeIndex(), 0, overlay.getBiomeIndex(), 0, baseChunk.getBiomeIndex().length);
        overlay.bukkitChunk = baseChunk.bukkitChunk;
        overlay.getTileEntities().putAll(baseChunk.getTileEntities());

        // TileEntityHashMap#put re-parents what it stores, so the copy above has just moved every
        // real tile entity in the chunk onto this overlay - and getCurrentChunk reports null for a
        // tile entity parented on a chunk that was never loaded, until the weak reference is
        // collected. Hand them back to the chunk they actually live in. The overlay is only ever
        // serialized and thrown away, so nothing reads its copy of the map.
        baseChunk.getTileEntities().values().forEach(tileEntity -> tileEntity.setCurrentChunk(baseChunk));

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

            IBlockData data = block.getBlockData();
            if (data == null) {
                continue;
            }
            section.setType(block.getX() & 15, block.getY() & 15, block.getZ() & 15, data);
        }

        return overlay;
    }

    public Chunk copyChunkWithOverrides(Chunk baseChunk) {
        return copyChunkWithOverrides(baseChunk, blocks.values());
    }

}
