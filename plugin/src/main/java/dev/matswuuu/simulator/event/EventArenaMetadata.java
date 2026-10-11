package dev.matswuuu.simulator.event;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Data
public class EventArenaMetadata {

    private UUID eventId;
    private Map<UUID, EventPlayerMetadata> playersMetadata = new HashMap<>();

    @SuppressWarnings("unchecked")
    public <T extends EventPlayerMetadata> Optional<T> getPlayerMetadata(UUID playerId) {
        return Optional.ofNullable((T) playersMetadata.get(playerId));
    }

    public void addPlayerMetadata(UUID playerId, EventPlayerMetadata playerMetadata) {
        playersMetadata.put(playerId, playerMetadata);
    }

}
