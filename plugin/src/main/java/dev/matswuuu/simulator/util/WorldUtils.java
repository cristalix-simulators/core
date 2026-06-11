package dev.matswuuu.simulator.util;

import lombok.experimental.UtilityClass;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import net.minecraft.server.v1_12_R1.World;
import org.apache.commons.io.FileUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_12_R1.CraftServer;
import org.bukkit.craftbukkit.v1_12_R1.CraftWorld;

import java.io.File;
import java.io.IOException;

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

}
