package dev.matswuuu.simulator.rank;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rank.config.RankCondition;
import dev.matswuuu.simulator.rank.config.RankLevel;

/**
 * How far a player got with a condition.
 *
 * @param condition    the condition the progress is about
 * @param currentLevel the rank the player reached, {@code null} when they reached none
 * @param nextLevel    the rank the player is working on, {@code null} when they reached them all
 * @param completed    how much of the counter the player has
 * @param progress     how far the player got towards {@code nextLevel}, from zero to one
 */
public record RankProgress(RankCondition condition,
                           RankLevel currentLevel,
                           RankLevel nextLevel,
                           BigNumber completed,
                           double progress) {
}
