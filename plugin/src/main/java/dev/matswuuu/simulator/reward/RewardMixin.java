package dev.matswuuu.simulator.reward;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.reward.config.DonateReward;
import dev.matswuuu.simulator.reward.config.GameObjectReward;
import dev.matswuuu.simulator.reward.config.PerkReward;
import dev.matswuuu.simulator.reward.config.StatReward;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = StatReward.class, name = StatReward.TYPE),
        @JsonSubTypes.Type(value = GameObjectReward.class, name = GameObjectReward.TYPE),
        @JsonSubTypes.Type(value = DonateReward.class, name = DonateReward.TYPE),
        @JsonSubTypes.Type(value = PerkReward.class, name = PerkReward.TYPE)
})
public abstract class RewardMixin {

}
