package dev.matswuuu.simulator.reward;

import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.reward.handler.RewardHandler;
import dev.matswuuu.simulator.util.Description;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

public class RewardHandlerRegistry {

    private final Set<RewardHandler<?, ?>> handlers = new HashSet<>();

    public RewardHandlerRegistry() {

    }

    public void registerHandler(RewardHandler<?, ?> handler) {
        handlers.add(handler);
    }

    @SuppressWarnings("unchecked")
    public <C extends RewardTarget, U extends Reward> RewardHandler<C, U> findHandler(C target, U reward) {
        return handlers.stream()
                .filter(handler -> handler.supports(target, reward))
                .findFirst()
                .map(handler -> (RewardHandler<C, U>) handler)
                .orElseThrow(() -> new IllegalStateException(
                        "No RewardHandler was found for %s and %s"
                                .formatted(target.getClass(), reward.getClass())
                ));
    }

    public void reward(HasRewards hasRewards, RewardTarget target) {
        for (Reward reward : hasRewards.getRewards()) {
            findHandler(target, reward).reward(target, reward);
        }
    }

    public Description getDescription(RewardTarget target,
                                      @Nullable Reward previousReward,
                                      Reward nextReward) {
        return findHandler(target, nextReward).getDescription(target, previousReward, nextReward);
    }

}
