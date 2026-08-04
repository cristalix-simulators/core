package dev.matswuuu.simulator;

import dev.matswuuu.message.ArenaMessageService;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.arena.EventArena;
import dev.matswuuu.simulator.config.ConfigModule;
import org.bukkit.plugin.Plugin;
import tools.jackson.databind.ObjectMapper;

public abstract class ArenaModule<T extends ConfigModule, A extends EventArena> extends SimulatorModule<T> {

    private final A arena;
    private MessageService messageService;

    public ArenaModule(A arena,
                       Plugin plugin,
                       ObjectMapper objectMapper,
                       T configModule) {
        super(plugin, objectMapper, configModule);
        this.arena = arena;
    }

    @Override
    public void init() {
        this.messageService = new ArenaMessageService(arena, plugin, ((EventPlugin) plugin).getObjectMapper());
    }

}
