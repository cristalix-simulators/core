package dev.matswuuu.simulator.restart;

import lombok.*;
import ru.cristalix.core.network.CorePackage;
import ru.cristalix.core.realm.RealmId;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RestartStatePayload extends CorePackage {

    private boolean scheduled;
    private long restartTimeMillis;
    private String reason;
    private RealmId queueRealm;

}
