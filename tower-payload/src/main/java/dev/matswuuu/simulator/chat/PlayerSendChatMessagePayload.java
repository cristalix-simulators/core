package dev.matswuuu.simulator.chat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlayerSendChatMessagePayload extends CorePackage {

    private UUID playerId;
    private String message;
    private UUID chatId;
    private Map<String, Object> metadata = new HashMap<>();

    private String json;

    public PlayerSendChatMessagePayload(UUID playerId, String message) {
        this.playerId = playerId;
        this.message = message;
    }

    public Map<String, Object> getMetadata() {
        if (metadata == null) {
            metadata = new HashMap<>();
        }
        return metadata;
    }

    public void putMetadata(String key, Object value) {
        getMetadata().put(key, value);
    }

}
