package dev.matswuuu.simulator.event;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.UUID;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class RetrieveUngivenEventRewardPayload extends CorePackage {

    private final UUID playerId;
    private int points;

}
