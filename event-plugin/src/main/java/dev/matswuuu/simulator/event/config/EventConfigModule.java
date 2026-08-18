package dev.matswuuu.simulator.event.config;

import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.config.BaseConfigModule;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

public abstract class EventConfigModule extends BaseConfigModule {

    private final Map<String, ArenaConfigModule> arenaConfigs;

    public EventConfigModule(ObjectMapper objectMapper,
                             Map<String, ArenaConfigModule> arenaConfigs) {
        super(objectMapper);
        this.arenaConfigs = arenaConfigs;
    }

    @SuppressWarnings("unchecked")
    public <T extends ArenaConfigModule> T requireConfigModule(String type) {
        T module = (T) arenaConfigs.get(type);
        if (module == null) {
            throw new IllegalStateException("Config is not registered for type: %s".formatted(type));
        }
        return module;
    }

    @Override
    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        arenaConfigs.values().forEach(configModule -> configModule.registerConfigs(service));
    }

}
