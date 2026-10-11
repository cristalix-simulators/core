package dev.matswuuu.simulator.battlepass;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.UUID;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class TryGiftBattlePassPayload extends CorePackage {

    private final UUID targetId;
    private boolean succeed;

}
