package dev.matswuuu.simulator.chat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.UUID;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlayerSendChatMessagePayload extends CorePackage {

    private UUID playerId;
    private String playerName;
    private String message;

}
