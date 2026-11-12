package dev.matswuuu.simulator.rank;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.stat.Stat;
import org.jetbrains.annotations.Nullable;
import dev.matswuuu.simulator.rank.config.RankCondition;
import dev.matswuuu.simulator.rank.config.RankConfig;
import dev.matswuuu.simulator.rank.config.RankLevel;
import dev.matswuuu.simulator.requirement.RequirementContext;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The ranks of the conditions a player has.
 *
 * <p>How far a player got on a condition is counted in a statistic of their own, so the
 * progress survives a restart and needs no document of its own. The game credits it
 * through the requirement of the condition, which the requirement system credits via
 * {@link RankRequirementDelegateListener}, or directly through
 * {@link #addProgress(SimulatorPlayer, String, BigNumber)}; the rank service reads it back
 * and works out which rank the player reached.
 */
public class RankService {

    /**
     * The prefix of the statistic every condition is counted under, so a condition can never
     * land on the statistic of something else.
     */
    private static final String STATISTIC_PREFIX = "rank:";

    private final ConfigSupplier<RankConfig> rankConfig;

    public RankService(ConfigSupplier<RankConfig> rankConfig) {
        this.rankConfig = rankConfig;
    }

    public List<RankCondition> getConditions() {
        return rankConfig.get().getConditions();
    }

    public Optional<RankCondition> getCondition(String conditionId) {
        return getConditions().stream()
                .filter(condition -> condition.getId().equals(conditionId))
                .findFirst();
    }

    /**
     * How far the player got with a condition.
     */
    public RankProgress getProgress(SimulatorPlayer simulatorPlayer, RankCondition condition) {
        BigNumber completed = simulatorPlayer.getStatistic(statisticKeyOf(condition));

        RankLevel currentLevel = null;
        RankLevel nextLevel = null;
        for (RankLevel level : condition.getRanks()) {
            if (completed.greaterThanOrEqual(level.getRequired())) {
                currentLevel = level;
            } else if (nextLevel == null) {
                nextLevel = level;
            }
        }

        double progress;
        progress = nextLevel == null
                ? 1
                : Math.clamp(completed.divide(nextLevel.getRequired()).toDouble(), 0, 1);
        return new RankProgress(condition, currentLevel, nextLevel, completed, progress);
    }

    /**
     * The stat bonus the player reached on a condition, or {@code null} when the player
     * reached no rank.
     */
    public @Nullable Stat getBonusStat(SimulatorPlayer simulatorPlayer, RankCondition condition) {
        RankLevel currentLevel = getProgress(simulatorPlayer, condition).currentLevel();
        return currentLevel == null ? null : currentLevel.getBonusStat();
    }

    /**
     * Credits the counter of a condition, which is what moves the player towards the next
     * rank.
     *
     * @param conditionId the condition to credit
     * @param amount      how much to credit, which may be negative
     * @throws IllegalStateException when the condition is not configured
     */
    public void addProgress(SimulatorPlayer simulatorPlayer, String conditionId, BigNumber amount) {
        RankCondition condition = getCondition(conditionId)
                .orElseThrow(() -> new IllegalStateException(
                        "No rank condition is configured. conditionId=%s".formatted(conditionId)));
        addProgress(simulatorPlayer, condition, amount);
    }

    /**
     * Credits the counter of a condition.
     */
    public void addProgress(SimulatorPlayer simulatorPlayer, RankCondition condition, BigNumber amount) {
        Stat before = getBonusStat(simulatorPlayer, condition);
        simulatorPlayer.incrementStatistic(statisticKeyOf(condition), amount);
        Stat after = getBonusStat(simulatorPlayer, condition);
        if (before == after) {
            return;
        }

        Set<String> changed = new HashSet<>();
        if (before != null && simulatorPlayer.isStatRegistered(before.getName())) {
            changed.add(before.getName());
        }
        if (after != null && simulatorPlayer.isStatRegistered(after.getName())) {
            changed.add(after.getName());
        }
        simulatorPlayer.invalidateStatCache(changed);
    }

    /**
     * Grants the player the stat bonus of the current rank of every condition.
     */
    public void registerStatProvider(SimulatorPlayer simulatorPlayer) {
        simulatorPlayer.registerStatProvider(new RankStatProvider(this, simulatorPlayer));
    }

    /**
     * One requirement context per condition that is driven by a requirement, so the
     * requirement system credits the conditions like any other progress.
     */
    public Collection<RequirementContext> getContexts(SimulatorPlayer simulatorPlayer) {
        List<RequirementContext> contexts = new ArrayList<>();
        for (RankCondition condition : getConditions()) {
            if (condition.getRequirement() != null) {
                contexts.add(new RankRequirementContext(simulatorPlayer, condition));
            }
        }
        return contexts;
    }

    static String statisticKeyOf(RankCondition condition) {
        return STATISTIC_PREFIX + condition.getId();
    }

}
