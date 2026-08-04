package dev.matswuuu.simulator;

import dev.matswuuu.simulator.config.ConfigModule;
import org.bukkit.plugin.Plugin;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public class EventModule<T extends ConfigModule> implements AppModule {

    protected final Plugin plugin;
    protected final ScheduledExecutorService executor;
    protected final ObjectMapper objectMapper;
    protected final T configModule;

    public EventModule(Plugin plugin,
                       ObjectMapper objectMapper,
                       T configModule) {
        this.plugin = plugin;
        this.executor = Executors.newScheduledThreadPool(0, Thread.ofVirtual().factory());
        this.objectMapper = objectMapper;
        this.configModule = configModule;
    }

    @Override
    public void destroy() {
        executor.shutdownNow();
    }

}
