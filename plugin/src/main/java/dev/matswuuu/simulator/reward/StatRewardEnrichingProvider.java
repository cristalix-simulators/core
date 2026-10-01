package dev.matswuuu.simulator.reward;

import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.reward.config.StatReward;
import dev.matswuuu.simulator.stat.EnrichingStatsProvider;
import dev.matswuuu.simulator.stat.Stat;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Supplier;

public class StatRewardEnrichingProvider implements EnrichingStatsProvider {

    private final Supplier<Collection<? extends HasRewards>> hasRewards;

    public StatRewardEnrichingProvider(Supplier<Collection<? extends HasRewards>> hasRewards) {
        this.hasRewards = hasRewards;
    }

    @Override
    public Collection<Stat> getStats() {
        Set<Stat> stats = new LinkedHashSet<>();
        for (HasRewards source : hasRewards.get()) {
            for (Reward reward : source.getRewards()) {
                if (reward instanceof StatReward) {
                    stats.add(((StatReward) reward).getStat());
                }
            }
        }
        return stats;
    }

}
