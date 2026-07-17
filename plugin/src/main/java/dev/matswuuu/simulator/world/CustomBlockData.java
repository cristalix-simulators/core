package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.util.WorldUtils;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Builder
@AllArgsConstructor
@Data
public class CustomBlockData {

    private final int x;
    private final int y;
    private final int z;
    private int typeId;
    private byte data;
    private float hardness;

    public CustomBlockData(int x, int y, int z, int typeId, byte data) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.typeId = typeId;
        this.data = data;
    }

    public CustomBlockData(int x, int y, int z) {
        this(x, y, z, 0, (byte) 0);
    }

    public CustomBlockData(long key) {
        this(WorldUtils.getBlockX(key), WorldUtils.getBlockY(key), WorldUtils.getBlockZ(key));
    }

    public CustomBlockData(CustomBlockData block) {
        this(
                block.getX(),
                block.getY(),
                block.getZ(),
                block.getTypeId(),
                block.getData(),
                block.getHardness()
        );
    }

    public long getKey() {
        return WorldUtils.getBlockKey(x, y, z);
    }

    public long getChunkKey() {
        return WorldUtils.getChunkKeyByBlock(x, z);
    }

    public short getPacked() {
        return (short) ((x & 15) << 12 | (z & 15) << 8 | (y & 0xFF));
    }

}
