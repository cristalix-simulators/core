package dev.matswuuu.simulator.util;

import dev.matswuuu.simulator.world.CustomBlockData;
import dev.matswuuu.simulator.world.CustomChunkData;
import lombok.experimental.UtilityClass;
import net.minecraft.server.v1_12_R1.*;
import org.apache.commons.io.FileUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_12_R1.CraftServer;
import org.bukkit.craftbukkit.v1_12_R1.CraftWorld;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.*;

@UtilityClass
public class WorldUtils {

    public World getNMSWorld(org.bukkit.World world) {
        return ((CraftWorld) world).getHandle();
    }

    public World getNMSWorld(Location location) {
        return getNMSWorld(location.getWorld());
    }

    public void disableWorld(String worldName) {
        var craftServer = (CraftServer) Bukkit.getServer();
        var world = craftServer.worlds.remove(worldName);
        var handle = ((CraftWorld) world).getHandle();
        MinecraftServer.SERVER.worlds.remove(handle);
    }

    public void unloadWorld(org.bukkit.World world, boolean removeDir) {
        File file = world.getWorldFolder();
        if (!Bukkit.unloadWorld(world, !removeDir)) {
            throw new RuntimeException("Error while unloading world: %s".formatted(world.getName()));
        }

        if (removeDir) {
            try {
                FileUtils.deleteDirectory(file);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public void unloadWorld(String worldName, boolean removeDir) {
        unloadWorld(Bukkit.getWorld(worldName), removeDir);
    }

    public long getBlockKey(int x, int y, int z) {
        return (long) x & 134217727L | ((long) z & 134217727L) << 27 | (long) y << 54;
    }

    public long getBlockKey(BlockPosition position) {
        return getBlockKey(position.getX(), position.getY(), position.getZ());
    }

    public int getBlockX(long key) {
        int x = (int) (key & 0x7FFFFFFL);
        if ((x & (1 << 26)) != 0) {
            x |= ~0x7FFFFFF;
        }
        return x;
    }

    public int getBlockZ(long key) {
        int z = (int) ((key >>> 27) & 0x7FFFFFFL);
        if ((z & (1 << 26)) != 0) {
            z |= ~0x7FFFFFF;
        }
        return z;
    }

    public int getBlockY(long key) {
        return (int) (key >> 54);
    }

    public long getChunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    public long getChunkKeyByBlock(int blockX, int blockZ) {
        int chunkX = blockX >> 4;
        int chunkZ = blockZ >> 4;
        return getChunkKey(chunkX, chunkZ);
    }

    public long getChunkKeyByBlockKey(long blockKey) {
        int x = getBlockX(blockKey);
        int z = getBlockZ(blockKey);
        return getChunkKeyByBlock(x, z);
    }

    public static int getChunkX(long key) {
        return (int) (key >> 32);
    }

    public static int getChunkZ(long key) {
        return (int) key;
    }

}
