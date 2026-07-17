package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.util.WorldUtils;
import it.unimi.dsi.fastutil.longs.Long2LongOpenCustomHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import lombok.Data;
import org.apache.commons.io.CopyUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

@Data
public class CustomWorldData {

    private final Map<Long, CustomChunkData> chunks = new Long2ObjectOpenHashMap<>();

    public Optional<CustomChunkData> getChunk(long key) {
        return Optional.ofNullable(chunks.get(key));
    }

    public CustomChunkData getOrAddChunk(long key) {
        CustomChunkData chunk = chunks.get(key);
        if (chunk == null) {
            chunk = new CustomChunkData(key);
            addChunk(chunk);
        }
        return chunk;
    }

    public void addChunk(CustomChunkData chunk) {
        chunks.put(chunk.getKey(), chunk);
    }

    public void removeChunk(long key) {
        chunks.remove(key);
    }

    public Optional<CustomBlockData> getBlock(long blockKey) {
        long chunkKey = WorldUtils.getChunkKeyByBlockKey(blockKey);
        Optional<CustomChunkData> chunk = getChunk(chunkKey);
        if (chunk.isEmpty()) {
            return Optional.empty();
        }
        return chunk.get().getBlock(blockKey);
    }

    public CustomBlockData getOrAddBlock(long blockKey,
                                         Function<Long, CustomBlockData> creator) {
        long chunkKey = WorldUtils.getChunkKeyByBlockKey(blockKey);
        CustomChunkData chunk = getOrAddChunk(chunkKey);
        return chunk.getOrAddBlock(blockKey, creator);
    }

    public CustomBlockData getOrAddBlock(long blockKey) {
        return getOrAddBlock(blockKey, CustomBlockData::new);
    }

    public void addBlock(CustomBlockData blockData) {
        long chunkKey = blockData.getChunkKey();
        CustomChunkData chunk = getOrAddChunk(chunkKey);
        chunk.addBlock(blockData);
    }

    public void removeBlock(CustomBlockData blockData) {
        long blockKey = blockData.getKey();
        long chunkKey = WorldUtils.getChunkKeyByBlockKey(blockKey);
        getChunk(chunkKey).ifPresent(chunk -> chunk.removeBlock(blockKey));
    }

}
