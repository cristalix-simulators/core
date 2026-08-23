package dev.matswuuu.simulator;

import dev.matswuuu.simulator.config.QueueConfigModule;
import dev.matswuuu.simulator.jackson.ObjectMapperModule;
import dev.matswuuu.simulator.wada.WadaModule;
import org.bukkit.plugin.java.JavaPlugin;
import tools.jackson.databind.ObjectMapper;

public class QueuePlugin extends SimulatorPlugin {

    @Override
    public void init() {
        ObjectMapperModule objectMapperModule = registerModule(new ObjectMapperModule());
        ObjectMapper objectMapper = objectMapperModule.buildMapper();

        QueueConfigModule configModule = registerModule(new QueueConfigModule(objectMapper));
        registerModule(new QueueModule(this, objectMapper, configModule));
    }

}
