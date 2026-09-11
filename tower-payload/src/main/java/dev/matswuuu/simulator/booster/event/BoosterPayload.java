package dev.matswuuu.simulator.booster.event;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class BoosterPayload extends CorePackage {

}
