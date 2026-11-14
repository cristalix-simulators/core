package dev.matswuuu.simulator.reward.handler.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.reward.GivenReward;
import dev.matswuuu.simulator.reward.RewardDescription;
import dev.matswuuu.simulator.reward.config.StatReward;
import dev.matswuuu.simulator.reward.handler.RewardHandler;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatService;

import java.util.Set;

public class StatRewardHandler implements RewardHandler<SimulatorPlayer, StatReward> {

    private final StatService statService;

    public StatRewardHandler(StatService statService) {
        this.statService = statService;
    }

    @Override
    public GivenReward reward(SimulatorPlayer target,
                              StatReward reward) {
        target.registerStatProvider(() -> Set.of(reward.getStat()));
        target.invalidateStatCache();
        return new GivenReward(reward, getQuantity(target, reward));
    }

    /**
     * Brings the stat back onto its {@code stat.yml} definition and copies the resolved
     * text display onto the reward, so the client can draw it without a stat lookup.
     *
     * <p>An explicitly configured display wins: only a reward with none gets the resolved
     * one, and the copy keeps later edits off the shared stat instance.
     */
    @Override
    public void enrich(StatReward reward) {
        statService.enrich(reward.getStat());
        reward.setDisplay(reward.getStat().getTextDisplay().copy());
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
