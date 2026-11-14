package dev.matswuuu.simulator.reward;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.reward.config.Reward;

/**
 * A reward that was actually applied to a target.
 *
 * @param reward the configured reward that was given
 * @param times  how much of the reward was given
 */
public record GivenReward(Reward reward, BigNumber times) {
}
