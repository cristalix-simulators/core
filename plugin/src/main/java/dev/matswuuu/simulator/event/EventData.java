package dev.matswuuu.simulator.event;

import dev.matswuuu.simulator.event.config.EventProperties;
import lombok.Data;
import ru.cristalix.core.multiarena.ArenaStatus;

import java.util.HashSet;
import java.util.Set;

@Data
public class EventData {

    private EventProperties properties;
    private EventState state;
    private Set<EventArenaData> arenas = new HashSet<>();

    public EventData(EventProperties properties) {
        this.properties = properties;
        this.state = EventState.PREPARING;
    }

    public int getOnline(ArenaStatus arenaStatus) {
        return arenas.stream()
                .filter(arena -> arena.getStatus() == arenaStatus)
                .mapToInt(arena -> arena.getPlayers().size())
                .sum();
    }

}
