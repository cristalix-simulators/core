package dev.matswuuu.simulator.arena;

import dev.matswuuu.message.ArenaMessageService;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.MessageServiceImpl;
import dev.matswuuu.simulator.AppModule;
import dev.matswuuu.simulator.EventPlugin;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import ru.cristalix.core.multiarena.Arena;
import ru.cristalix.core.multiarena.ArenaData;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashSet;
import java.util.Set;

public abstract class EventArena extends Arena {

    private final Set<AppModule> modules = new HashSet<>();

    public EventArena(EventPlugin plugin, ArenaData data) {
        super(plugin, data);
    }

    public abstract void init();

    public <T extends AppModule> T registerModule(T module) {
        modules.add(module);
        module.init();
        return module;
    }

    @Override
    public final void initialize() {
        init();
    }

    @Override
    protected final void onClose() {
        super.onClose();
        for (AppModule module : modules) {
            module.destroy();
        }
    }

}
