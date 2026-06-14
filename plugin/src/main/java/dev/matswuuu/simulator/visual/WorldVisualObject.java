package dev.matswuuu.simulator.visual;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.Data;
import lombok.EqualsAndHashCode;
import net.minecraft.server.v1_12_R1.EntityPlayer;
import net.minecraft.server.v1_12_R1.PlayerChunk;
import net.minecraft.server.v1_12_R1.PlayerChunkMap;
import net.minecraft.server.v1_12_R1.WorldServer;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.craftbukkit.v1_12_R1.CraftWorld;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftPlayer;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@EqualsAndHashCode(callSuper = true)
@Data
public abstract class WorldVisualObject extends VisualObject {

    protected Location location;

    public WorldVisualObject(Location location) {
        setLocation(location);
    }

    public static Set<Chunk> getVisibleChunks(Player player) {
        EntityPlayer entityPlayer = ((CraftPlayer) player).getHandle();
        WorldServer nmsWorld = entityPlayer.getCurrentWorld();
        PlayerChunkMap playerChunkMap = nmsWorld.getPlayerChunkMap();

        int centerX = (int) entityPlayer.locX >> 4;
        int centerZ = (int) entityPlayer.locZ >> 4;
        int viewDistance = entityPlayer.getViewDistance();
        Set<Chunk> chunks = new HashSet<>();

        for (int x = centerX - viewDistance; x <= centerX + viewDistance; x++) {
            for (int z = centerZ - viewDistance; z <= centerZ + viewDistance; z++) {
                if (!playerChunkMap.a(entityPlayer, x, z)) continue;

                PlayerChunk playerChunk = playerChunkMap.getChunk(x, z);
                if (playerChunk == null) continue;

                net.minecraft.server.v1_12_R1.Chunk chunk = playerChunk.f();
                if (chunk == null || chunk.bukkitChunk == null) continue;

                chunks.add(chunk.bukkitChunk);
            }
        }

        return chunks;
    }

    public UUID getWorldId() {
        return location.getWorld().getUID();
    }

    public long getChunkKey() {
        return location.getChunk().getChunkKey();
    }

    public Set<SimulatorPlayer> getChunkViewers() {
        Location location = getLocation();
        Chunk chunk = location.getChunk();
        World world = location.getWorld();

        WorldServer nmsWorld = ((CraftWorld) world).getHandle();
        PlayerChunkMap playerChunkMap = nmsWorld.getPlayerChunkMap();
        PlayerChunk playerChunk = playerChunkMap.getChunk(chunk.getX(), chunk.getZ());

        if (playerChunk == null) {
            return Collections.emptySet();
        } else {
            return playerChunk.c.stream()
                    .filter(e -> isCanView(e.getUniqueID()))
                    .map(e -> e.getBukkitEntity().<SimulatorPlayer>getBungeePlayer())
                    .collect(Collectors.toSet());
        }
    }

}
