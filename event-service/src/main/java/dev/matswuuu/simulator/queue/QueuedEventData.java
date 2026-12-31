package dev.matswuuu.simulator.queue;

import com.google.gson.JsonObject;
import dev.matswuuu.simulator.event.EventSettings;
import lombok.Data;

import java.util.*;

@Data
public class QueuedEventData {

    private final UUID id = UUID.randomUUID();
    private final EventSettings settings;
    private final Map<UUID, JsonObject> players = new HashMap<>();
    private QueuedEventState state = QueuedEventState.WAITING_FOR_PLAYERS;
    /** Epoch millis when the arena for this event was requested, or {@code 0} if not requested yet. */
    private long startTime;

    public int getOnlinePlayers() {
        return players.size();
    }

    public boolean canStart() {
        return state == QueuedEventState.WAITING_FOR_PLAYERS
                && getOnlinePlayers() >= settings.getMinPlayers();
    }

    public Map<UUID, JsonObject> addPlayers(Map<UUID, JsonObject> players) {
        if (state == QueuedEventState.STARTED) {
            return players;
        }

        int maxPlayers = settings.getMaxPlayers();
        int capacity = maxPlayers - getOnlinePlayers();
        if (capacity <= 0) {
            return players;
        }

        Map<UUID, JsonObject> leftover = new LinkedHashMap<>(players);
        int toAdd = Math.min(capacity, leftover.size());
        Iterator<Map.Entry<UUID, JsonObject>> iterator = leftover.entrySet().iterator();
        while (toAdd-- > 0 && iterator.hasNext()) {
            Map.Entry<UUID, JsonObject> entry = iterator.next();
            this.players.put(entry.getKey(), entry.getValue());
            iterator.remove();
        }

        return leftover;
    }
}
