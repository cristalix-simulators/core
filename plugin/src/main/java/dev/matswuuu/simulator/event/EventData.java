package dev.matswuuu.simulator.event;

import dev.matswuuu.simulator.event.config.EventProperties;
import lombok.Data;
import ru.cristalix.core.multiarena.ArenaStatus;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Data
public class EventData {

    private EventProperties properties;
    private EventState state;
    private Set<EventArenaData> arenas = new HashSet<>();
    private final Set<UUID> registeredPlayers = ConcurrentHashMap.newKeySet();

    public EventData(EventProperties properties) {
        this.properties = properties;
        this.state = EventState.PREPARING;
    }

    /**
     * Records a player registration for this event.
     *
     * @return true the first time the player registers, false for any repeat. Registration is
     * client-driven and unthrottled, so callers use this to credit event-join requirements
     * exactly once per event instead of once per click.
     */
    public boolean registerOnce(UUID playerId) {
        return registeredPlayers.add(playerId);
    }

    public int getOnline(ArenaStatus arenaStatus) {
        return arenas.stream()
                .filter(arena -> arena.getStatus() == arenaStatus)
                .mapToInt(arena -> arena.getPlayers().size())
                .sum();
    }

}
