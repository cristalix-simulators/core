package dev.matswuuu.simulator.reward.handler.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.reward.RewardDescription;
import dev.matswuuu.simulator.reward.config.StatReward;
import dev.matswuuu.simulator.reward.handler.RewardHandler;
import dev.matswuuu.simulator.stat.Stat;

import java.util.Set;

public class StatRewardHandler implements RewardHandler<SimulatorPlayer, StatReward> {

    @Override
    public void reward(SimulatorPlayer target,
                       StatReward reward) {
        target.registerStatProvider(() -> Set.of(reward.getStat()));
        target.invalidateStatCache();
    }

    @Override
    public RewardDescription getDescription(SimulatorPlayer target,
                                            StatReward previousReward,
                                            StatReward nextReward) {
        String displayName = nextReward.getStat().getDisplayName();
        String previousValue = previousReward == null
                ? "0" : previousReward.getStat().getDisplayValue();
        String nextValue = nextReward.getStat().getDisplayValue();

        return RewardDescription.builder()
                .displayName(displayName)
                .previousValue(previousValue)
                .currentValue(nextValue)
                .build();
    }

    @Override
    public BigNumber getQuantity(SimulatorPlayer target, StatReward reward) {
        return new BigNumber(reward.getStat().getValue());
    }

}
