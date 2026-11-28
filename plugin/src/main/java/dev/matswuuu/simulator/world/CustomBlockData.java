package dev.matswuuu.simulator.world;

import dev.matswuuu.simulator.util.WorldUtils;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import net.minecraft.server.v1_12_R1.Block;
import net.minecraft.server.v1_12_R1.IBlockData;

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

    public boolean usesControlledMiningInput() {
        return false;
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

    /**
     * The server side state this fake block stands for. {@code fromLegacyData} rather than
     * {@code Block.getByCombinedId} on purpose: the latter masks the metadata down to four bits,
     * which loses every block state the 1.13 flattening added on top of the legacy nibble - the
     * open/closed and upper/lower halves of a trapdoor and the hinge side of a door among them.
     * Returns null for an id the server does not know, so callers can skip the block instead of
     * writing a null state into a packet.
     */
    @SuppressWarnings("deprecation")
    public IBlockData getBlockData() {
        Block block = Block.getById(typeId);
        return block != null ? block.fromLegacyData(data & 0xFF) : null;
    }

}
