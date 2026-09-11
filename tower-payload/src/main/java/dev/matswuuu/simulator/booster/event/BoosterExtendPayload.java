package dev.matswuuu.simulator.booster.event;

import dev.matswuuu.simulator.booster.Booster;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Data
public class BoosterExtendPayload extends BoosterPayload {

    private Booster booster;

}
