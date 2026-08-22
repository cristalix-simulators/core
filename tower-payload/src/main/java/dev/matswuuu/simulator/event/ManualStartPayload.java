package dev.matswuuu.simulator.event;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class ManualStartPayload extends CorePackage {

    private final String eventId;
    private final boolean force;
    private String responseMessage;

}
