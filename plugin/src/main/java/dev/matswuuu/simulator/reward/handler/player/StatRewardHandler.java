package dev.matswuuu.simulator.reward.handler.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.reward.config.GameObjectReward;
import dev.matswuuu.simulator.reward.config.StatReward;
import dev.matswuuu.simulator.reward.handler.RewardHandler;
import dev.matswuuu.simulator.util.Description;

public class StatRewardHandler implements RewardHandler<SimulatorPlayer, StatReward> {

    @Override
    public void reward(SimulatorPlayer target,
                       StatReward reward) {

    }

    @Override
    public Description getDescription(SimulatorPlayer target,
                                      StatReward previousReward,
                                      StatReward nextReward) {
        String displayName = nextReward.getStat().getDisplayName();
        String previousValue = previousReward == null
                ? "0" : previousReward.getStat().getDisplayValue();
        String nextValue = nextReward.getStat().getDisplayValue();

        return Description.builder()
                .displayName(displayName)
                .info("§a%s §7\uE430 §a%s".formatted(previousValue, nextValue))
                .build();
    }

    @Override
    public BigNumber getQuantity(SimulatorPlayer target, StatReward reward) {
        return new BigNumber(reward.getStat().getValue());
    }

}
