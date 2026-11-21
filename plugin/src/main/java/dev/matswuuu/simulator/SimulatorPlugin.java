package dev.matswuuu.simulator;

import com.destroystokyo.paper.PaperConfig;
import dev.matswuuu.fakeentity.FakeEntityAPI;
import dev.matswuuu.simulator.logging.SimulatorLoggingModule;
import dev.matswuuu.simulator.util.PropertyUtils;
import lombok.extern.slf4j.Slf4j;
import net.cristalix.paper.DefaultChunkData;
import net.cristalix.paper.biome.EmptyChunkBiome;
import net.cristalix.paper.light.FixedChunkLight;
import net.diamondden.fix.ItemNbtDataFixer;
import net.minecraft.server.v1_12_R1.*;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.spigotmc.SpigotConfig;
import ru.cristalix.core.mod.provider.FolderModsProvider;
import ru.cristalix.core.mod.sync.IModSyncService;

import java.nio.file.Paths;
import java.util.*;

@Slf4j
public abstract class SimulatorPlugin extends JavaPlugin {

    public static final String PROFILE = PropertyUtils.getPropertyOrEnv("PROFILE");
    public static final String NAMESPACE = PropertyUtils.getPropertyOrEnv("SIMULATOR_NAMESPACE");
    private final Set<AppModule> modules = new LinkedHashSet<>();
    private FakeEntityAPI fakeEntityApi;

    public SimulatorPlugin() {

    }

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
        ItemNbtDataFixer.DISABLE_LACH_CRASH_FIX = true;
        World.DISABLE_BLOCK_PHYSICS = true;
        Chunk.DISABLE_LIGHT_PROCESSING = true;
        PaperConfig.savePlayerData = false;
        PaperConfig.disableChunkLight = true;
        EntityHuman.DISABLE_ATTACK_CRIT = true;
        EntityHuman.DISABLE_ATTACK_SWEEP = true;
        AdvancementDataWorld.REGISTRY.a();
        Bukkit.getServer().clearRecipes();

        ((AttributeRanged) GenericAttributes.maxHealth).b = Double.MAX_VALUE;
        SpigotConfig.maxHealth = Double.MAX_VALUE;

        PropertyManager propertyManager = DedicatedServer.SERVER.getPropertyManager();
        // Allow interactions by non-op players in spawn area
        propertyManager.setProperty("spawn-protection", 0);

        // Allow players to stand on fake blocks
        propertyManager.setProperty("allow-flight", true);
        MinecraftServer.SERVER.setAllowFlight(true);
    }

    @Override
    public final void onEnable() {
        log.info("Starting. profile={}, namespace={}", PROFILE, NAMESPACE);
        registerModule(new SimulatorLoggingModule(NAMESPACE));
        fakeEntityApi = FakeEntityAPI.init(this);

        IModSyncService modSyncService = IModSyncService.register(this);
        modSyncService.registerProvider(new FolderModsProvider(Paths.get("./mods")));

        init();
    }

    @Override
    public final void onDisable() {
        List<AppModule> registered = new ArrayList<>(modules);
        Collections.reverse(registered);
        for (AppModule module : registered) {
            module.destroy();
        }
        fakeEntityApi.shutdown();
    }

}
