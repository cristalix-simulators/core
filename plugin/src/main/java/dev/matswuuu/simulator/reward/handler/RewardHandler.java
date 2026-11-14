package dev.matswuuu.simulator.reward.handler;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.reward.GivenReward;
import dev.matswuuu.simulator.reward.RewardDescription;
import dev.matswuuu.simulator.reward.RewardTarget;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.util.GenericUtils;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Type;

public interface RewardHandler<C extends RewardTarget, U extends Reward> {

    default boolean supports(RewardTarget target, Reward reward) {
        return GenericUtils.matchByGenericInterface(getClass(), target, reward);
    }

    /**
     * Whether this handler can enrich the reward without a target.
     *
     * <p>Matched against the reward type argument only, rather than by calling
     * {@link #supports(RewardTarget, Reward)} with a null target: a handler may
     * override that method and dereference the target, which would break config-time
     * enrichment where no player is available.
     */
    default boolean supports(Reward reward) {
        Type[] typeArguments = GenericUtils.getTypeArguments(getClass());
        return GenericUtils.match(getClass(), new Type[]{typeArguments[1]}, reward);
    }

    /**
     * Applies the reward to the target.
     *
     * @return what was given, or {@code null} if nothing was given
     */
    @Nullable
    GivenReward reward(C target, U reward);

    /**
     * Fills config-time derived state on the reward, for now its {@code display}.
     * Runs without a target, so it must only read config and service state, never player state.
     * The default is a no-op for handlers with nothing to resolve.
     */
    default void enrich(U reward) {
    }

    default RewardDescription getDescription(C target, U previousReward, U nextReward) {
        return RewardDescription.builder().build();
    }

    default BigNumber getQuantity(C target, U reward) {
        return new BigNumber(1);
    }

}
