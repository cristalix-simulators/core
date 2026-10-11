package dev.matswuuu.simulator.booster.event;

import dev.matswuuu.simulator.booster.Booster;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.Set;
import java.util.UUID;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Data
public class PlayerRewardForBoosterThxPayload extends BoosterPayload {

    private UUID target;
    private Set<Booster> boosters;

}
