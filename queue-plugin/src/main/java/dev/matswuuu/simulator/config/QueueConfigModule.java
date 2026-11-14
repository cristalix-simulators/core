package dev.matswuuu.simulator.config;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.queue.config.QueueConfig;
import lombok.Getter;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.util.function.Predicate;

public class QueueConfigModule extends BaseConfigModule {

    @Getter
    private ConfigSupplier<QueueConfig> queueConfig;

    public QueueConfigModule(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public Predicate<Path> getConfigFilter() {
        return ConfigDirectory.filter();
    }

    @Override
    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        this.queueConfig = service.registerConfig(QueueConfig.class, "simulator.queue");
    }

}
