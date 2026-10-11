package dev.matswuuu.simulator.event;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.Map;
import java.util.UUID;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class SaveEventRewardPayload extends CorePackage {

    private final String eventId;
    private final Map<UUID, Integer> places;

}
