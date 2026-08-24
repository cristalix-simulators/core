package dev.matswuuu.simulator.restart;

import lombok.*;
import ru.cristalix.core.network.CorePackage;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleRestartPayload extends CorePackage {

    private long delayMillis;
    private String reason;

}
