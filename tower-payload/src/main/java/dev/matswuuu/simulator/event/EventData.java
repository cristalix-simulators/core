package dev.matswuuu.simulator.event;

import com.google.gson.JsonObject;
import lombok.Data;
import ru.cristalix.core.realm.RealmId;

import java.util.*;

@Data
public class EventData {

    private final UUID id = UUID.randomUUID();
    private final EventSettings settings;
    private final Map<UUID, JsonObject> players = new HashMap<>();
    private EventState state = EventState.WAITING_FOR_PLAYERS;

    public int getOnlinePlayers() {
        return players.size();
    }

    public boolean canStart() {
        return state == EventState.WAITING_FOR_PLAYERS
                && getOnlinePlayers() >= settings.getMinPlayers();
    }

    public Map<UUID, JsonObject> addPlayers(Map<UUID, JsonObject> players) {
        if (state == EventState.STARTED) {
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
