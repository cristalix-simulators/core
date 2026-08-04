package dev.matswuuu.simulator;

import net.cristalix.paper.DefaultChunkData;
import net.cristalix.paper.biome.EmptyChunkBiome;
import net.cristalix.paper.light.FixedChunkLight;
import net.minecraft.server.v1_12_R1.DedicatedServer;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import net.minecraft.server.v1_12_R1.PropertyManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Set;

public abstract class SimulatorPlugin extends JavaPlugin {

    public static final String PROFILE = System.getenv().getOrDefault("PROFILE", "dev");

    private final Set<AppModule> modules = new HashSet<>();

    public abstract void init();

    public <T extends AppModule> T registerModule(T module) {
        modules.add(module);
        module.init();
        return module;
    }

    @Override
    public final void onLoad() {
        MinecraftServer.DISABLE_TIME_UPDATE = true;
        DefaultChunkData.biome = EmptyChunkBiome.INSTANCE;
        DefaultChunkData.chunkLight = new FixedChunkLight((byte) 15);

        PropertyManager propertyManager = DedicatedServer.SERVER.getPropertyManager();
        // Allow interactions by non-op players in spawn area
        propertyManager.setProperty("spawn-protection", 0);

        // Allow players to stand on fake blocks
        propertyManager.setProperty("allow-flight", true);
        MinecraftServer.SERVER.setAllowFlight(true);
    }

    @Override
    public final void onEnable() {
        init();
    }

    @Override
    public final void onDisable() {
        for (AppModule module : modules) {
            module.destroy();
        }
    }

}
