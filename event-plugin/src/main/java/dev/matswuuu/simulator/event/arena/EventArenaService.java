package dev.matswuuu.simulator.event.arena;

import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.event.EventSettings;
import ru.cristalix.core.multiarena.ArenaData;
import ru.cristalix.core.multiarena.ArenaInfo;
import ru.cristalix.core.multiarena.IArenaController;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

public class EventArenaService {

    private final Map<String, Function<ArenaData, EventArena<?>>> factories = new HashMap<>();
    private final IArenaController<EventArena<?>> arenaController;

    public EventArenaService(IArenaController<EventArena<?>> arenaController) {
        this.arenaController = arenaController;
        init();
    }

    public void registerArena(String type, Function<ArenaData, EventArena<?>> factory) {
        factories.put(type, factory);
    }

    private void init() {
        arenaController.setCreateHandler(EventSettings.getArenaName(SimulatorPlugin.PROFILE), arenaData -> {
            ArenaInfo arenaInfo = arenaData.getInfo();
            String arenaType = arenaInfo.getType();
            var factory = factories.get(arenaType);
            if (factory == null) {
                throw new IllegalStateException("No factory found for arena type: %s".formatted(arenaType));
            }
            return factory.apply(arenaData);
        });
    }

}
