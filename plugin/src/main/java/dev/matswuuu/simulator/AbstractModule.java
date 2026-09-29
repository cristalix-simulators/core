package dev.matswuuu.simulator;

import dev.matswuuu.simulator.config.BaseConfigModule;
import org.bukkit.plugin.Plugin;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public abstract class AbstractModule<T extends BaseConfigModule> implements AppModule {

    protected final Plugin plugin;
    protected final ScheduledExecutorService executor;
    protected final ObjectMapper objectMapper;
    protected final T configModule;

    public AbstractModule(Plugin plugin,
                          ObjectMapper objectMapper,
                          T configModule) {
        this.plugin = plugin;
        this.executor = Executors.newScheduledThreadPool(0, Thread.ofVirtual().factory());
        this.objectMapper = objectMapper;
        this.configModule = configModule;
    }

    public abstract void preInit();

    public abstract void postInit();

    protected void registerBeans() {

    }

    protected void registerEventListeners() {

    }

    protected void registerMessageListeners() {

    }

    protected void registerCommands() {

    }

    @Override
    public void init() {
        preInit();
        registerBeans();
        postInit();

        registerEventListeners();
        registerMessageListeners();
        registerCommands();
    }

    @Override
    public void destroy() {
        executor.shutdownNow();
    }

}
