package dev.matswuuu.simulator.event;

import com.google.gson.JsonObject;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class PlayersJoinEventPayload extends CorePackage {

    private final EventSettings settings;
    private final Map<UUID, JsonObject> players;

}
