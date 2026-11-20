package dev.matswuuu.simulator.reward;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.reward.handler.RewardHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class RewardService {

    private final Set<RewardHandler<?, ?>> handlers = new HashSet<>();

    public RewardService() {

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
                                .formatted(String.valueOf(target), reward.getClass())
                ));
    }

    @SuppressWarnings("rawtypes")
    private RewardHandler findHandler(Reward reward) {
        return handlers.stream()
                .filter(handler -> handler.supports(reward))
                .findFirst()
                .map(handler -> (RewardHandler) handler)
                .orElseThrow(() -> new IllegalStateException(
                        "No RewardHandler was found for %s".formatted(reward.getClass())
                ));
    }

    /**
     * @return the rewards that were actually given; rewards that rolled nothing are left out
     */
    public List<GivenReward> reward(Collection<Reward> rewards, RewardTarget target) {
        List<GivenReward> givenRewards = new ArrayList<>();
        for (Reward reward : rewards) {
            GivenReward givenReward = findHandler(target, reward).reward(target, reward);
            if (givenReward != null) {
                givenRewards.add(givenReward);
            }
        }
        return givenRewards;
    }

    public List<GivenReward> reward(HasRewards hasRewards, RewardTarget target) {
        return reward(hasRewards.getRewards(), target);
    }

    @SuppressWarnings("unchecked")
    public void enrich(HasRewards hasRewards) {
        for (Reward reward : hasRewards.getRewards()) {
            findHandler(reward).enrich(reward);
        }
    }

    public void enrich(Collection<? extends HasRewards> hasRewards) {
        for (HasRewards hasReward : hasRewards) {
            enrich(hasReward);
        }
    }

    /**
     * Applies only persistent rewards ({@code !isOneTime}).
     * One-time rewards are applied once when given and must not be re-applied here.
     */
    public void applyPersistent(HasRewards hasRewards, RewardTarget target) {
        for (Reward reward : hasRewards.getRewards()) {
            if (!reward.isOneTime()) {
                findHandler(target, reward).reward(target, reward);
            }
        }
    }

    public RewardDescription getDescription(RewardTarget target,
                                            @Nullable Reward previousReward,
                                            Reward nextReward) {
        return findHandler(target, nextReward).getDescription(target, previousReward, nextReward);
    }

    public BigNumber getQuantity(RewardTarget target,
                                 Reward reward) {
        return findHandler(target, reward).getQuantity(target, reward);
    }

}
