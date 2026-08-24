package dev.matswuuu.simulator.queue.initializer;

import dev.matswuuu.simulator.util.EmptyChunkGenerator;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import net.minecraft.server.v1_12_R1.WorldServer;
import org.apache.commons.io.FileUtils;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.craftbukkit.v1_12_R1.CraftServer;
import org.bukkit.craftbukkit.v1_12_R1.CraftWorld;

@Slf4j
public class WorldInitializer {

    private static final String OLD_WORLD_NAME = "world";
    private static final String QUEUE_WORLD_NAME = "end";

    public WorldInitializer() {
        EmptyChunkGenerator emptyChunkGenerator = new EmptyChunkGenerator();

        MinecraftServer minecraftServer = MinecraftServer.SERVER;
        CraftServer server = minecraftServer.server;

        World oldWorld = Bukkit.getWorld(OLD_WORLD_NAME);
        server.unloadWorld(OLD_WORLD_NAME, false);

        World end = server.createWorld(QUEUE_WORLD_NAME, World.Environment.THE_END, emptyChunkGenerator);
        end.setGameRuleValue("doDaylightCycle", "false");
        end.setGameRuleValue("doWeatherCycle", "false");
        end.setSpawnLocation(0, 90, 0);

        WorldServer worldServer = ((CraftWorld) end).getHandle();
        server.worlds.clear();
        server.worlds.put(end.getName(), end);

        minecraftServer.worlds.clear();
        minecraftServer.worldServer = new WorldServer[1];
        minecraftServer.worldServer[0] = worldServer;

        worldServer.getPlayerChunkMap().a(1);

        minecraftServer.worlds.add(worldServer);

        if (oldWorld == null) {
            return;
        }
        try {
            FileUtils.deleteDirectory(oldWorld.getWorldFolder());
        } catch (Exception e) {
            log.error("Failed to delete old world directory", e);
        }
    }

}
