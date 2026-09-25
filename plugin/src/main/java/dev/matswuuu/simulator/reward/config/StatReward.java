package dev.matswuuu.simulator.reward.config;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.reward.HasRewards;
import dev.matswuuu.simulator.stat.EnrichingStatsProvider;
import dev.matswuuu.simulator.stat.Stat;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Collection;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@EqualsAndHashCode(callSuper = true)
@Data
public class StatReward extends Reward {

    @NotNull
    private Stat stat;

    @Override
    public boolean isAncestorTo(Reward reward) {
        if (!(reward instanceof StatReward statReward)) return false;
        if (statReward.getStat().getClass() != stat.getClass()) return false;
        return statReward.getStat().getName().equals(stat.getName());
    }

    @Override
    public boolean isOneTime() {
        return false;
    }

    public static class EnrichingProvider implements EnrichingStatsProvider {

        private final Supplier<Collection<? extends HasRewards>> hasRewards;

        public EnrichingProvider(Supplier<Collection<? extends HasRewards>> hasRewards) {
            this.hasRewards = hasRewards;
        }

        @Override
        public Collection<Stat> getStats() {
            return hasRewards.get().stream()
                    .flatMap(v -> v.getRewards().stream())
                    .filter(reward -> reward instanceof StatReward)
                    .map(statReward -> ((StatReward) statReward).getStat())
                    .collect(Collectors.toSet());
        }

    }

}
