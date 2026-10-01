package dev.matswuuu.simulator.reward.handler;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.reward.RewardDescription;
import dev.matswuuu.simulator.reward.RewardTarget;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.util.GenericUtils;

public interface RewardHandler<C extends RewardTarget, U extends Reward> {

    default boolean supports(RewardTarget target, Reward reward) {
        return GenericUtils.matchByGenericInterface(getClass(), target, reward);
    }

    void reward(C target, U reward);

    default RewardDescription getDescription(C target, U previousReward, U nextReward) {
        return RewardDescription.builder().build();
    }

    default BigNumber getQuantity(C target, U reward) {
        return new BigNumber(1);
    }

}
