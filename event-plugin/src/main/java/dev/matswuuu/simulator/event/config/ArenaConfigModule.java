package dev.matswuuu.simulator.event.config;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.config.BaseConfigModule;
import dev.matswuuu.simulator.event.booster.config.BoosterConfig;
import dev.matswuuu.simulator.event.lifecycle.EventLifecycleConfig;
import dev.matswuuu.simulator.event.player.config.PlayerConfig;
import dev.matswuuu.simulator.resourcepack.ResourcePackConfig;
import dev.matswuuu.simulator.event.world.config.EventWorldConfig;
import dev.matswuuu.wada.WadaAddons;
import lombok.Getter;

import java.nio.file.Path;
import java.sql.SQLOutput;
import java.util.function.Predicate;

public abstract class ArenaConfigModule extends BaseConfigModule {

    @Getter
    private ConfigSupplier<EventWorldConfig> worldConfig;
    @Getter
    private ConfigSupplier<EventLifecycleConfig> lifecycleConfig;
    @Getter
    private ConfigSupplier<PlayerConfig> playerConfig;
    @Getter
    private ConfigSupplier<BoosterConfig> boosterConfig;

    public ArenaConfigModule() {
        super(null);
    }

    public abstract String getPath();

    public void registerConfigs(ConfigurationService service) {
        this.resourcePackConfig = service.registerConfig(ResourcePackConfig.class, "simulator.resourcePack");

        String path = "simulator.event.%s.".formatted(getPath());
        this.worldConfig = service.registerConfig(EventWorldConfig.class, path + "world");
        this.lifecycleConfig = service.registerConfig(EventLifecycleConfig.class, path + "lifecycle");
        this.playerConfig = service.registerConfig(PlayerConfig.class, path + "player");
        this.boosterConfig = service.registerConfig(BoosterConfig.class, path + "booster");

        wadaConfigModule.register(path, service);
        if (WadaAddons.get() != null) {
            wadaAddonsConfigModule.register(path, service);
        }
    }

    @Override
    public Predicate<Path> getConfigFilter() {
        return _ -> true;
    }

    @Override
    public void init() {

    }

}
