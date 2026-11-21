package dev.matswuuu.simulator.event.arena;

import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.event.EventSettings;
import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.multiarena.ArenaData;
import ru.cristalix.core.multiarena.ArenaInfo;
import ru.cristalix.core.multiarena.IArenaController;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Slf4j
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
        String arenaName = EventSettings.getArenaName(SimulatorPlugin.PROFILE);
        log.info("Set arena create handler. arenaName={}", arenaName);
        arenaController.setCreateHandler(arenaName, arenaData -> {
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
