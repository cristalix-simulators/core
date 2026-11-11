package dev.matswuuu.simulator.rank;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rank.config.RankCondition;
import dev.matswuuu.simulator.rank.config.RankConfig;
import dev.matswuuu.simulator.rank.config.RankLevel;
import lombok.extern.slf4j.Slf4j;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The ranks of the conditions a player has.
 *
 * <p>How far a player got on a condition is counted in a statistic of their own, so the
 * progress survives a restart and needs no document of its own. The game credits it
 * through {@link #addProgress(SimulatorPlayer, String, BigNumber)}; the rank service only
 * reads it back and works out which rank the player reached.
 */
@Slf4j
public class RankService {

    /**
     * The prefix of the statistic every condition is counted under, so a condition can never
     * land on the statistic of something else.
     */
    private static final String STATISTIC_PREFIX = "rank:";

    private final ConfigSupplier<RankConfig> rankConfig;

    public RankService(ConfigSupplier<RankConfig> rankConfig) {
        this.rankConfig = rankConfig;
        validate(rankConfig.get());
        rankConfig.onReload(this::validate);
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
        BigNumber completed = simulatorPlayer.getStatistic(statisticKey(condition));

        RankLevel currentLevel = null;
        RankLevel nextLevel = null;
        for (RankLevel level : condition.getRanks()) {
            if (completed.greaterThanOrEqual(level.getRequired())) {
                currentLevel = level;
            } else if (nextLevel == null) {
                nextLevel = level;
            }
        }

        double progress = nextLevel == null ? 1 : progress(completed, nextLevel.getRequired());
        return new RankProgress(condition, currentLevel, nextLevel, completed, progress);
    }

    /**
     * The bonus the player reached on a condition, in percent. A player who reached no rank
     * gets nothing.
     */
    public double getBonus(SimulatorPlayer simulatorPlayer, RankCondition condition) {
        RankLevel currentLevel = getProgress(simulatorPlayer, condition).currentLevel();
        return currentLevel == null ? 0 : currentLevel.getBonus();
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
        simulatorPlayer.incrementStatistic(statisticKey(condition), amount);
    }

    /**
     * The key the progress of a condition is counted under.
     */
    public String statisticKey(RankCondition condition) {
        return STATISTIC_PREFIX + condition.getStatisticKey();
    }

    /**
     * How far the player got towards a rank, as a fraction of what it asks for.
     */
    private static double progress(BigNumber completed, BigNumber required) {
        if (required.toDouble() <= 0) {
            return 1;
        }
        double progress = completed.toDouble() / required.toDouble();
        return Math.min(1, Math.max(0, progress));
    }

    /**
     * Checks that the config describes ranks that can be reached.
     *
     * <p>The condition ids have to be unique, because the menu picks a condition by its id,
     * and the ranks of a condition have to go up in both number and in what they ask for: a
     * rank that asks for less than the rank before it is one the player reaches on the way
     * to the other, and the menu would show them in an order the player cannot walk.
     */
    private void validate(RankConfig config) {
        if (config.getConditions().isEmpty()) {
            log.warn("No rank conditions are configured, the rank menu will be empty.");
        }

        Set<String> conditionIds = new HashSet<>();
        for (RankCondition condition : config.getConditions()) {
            if (!conditionIds.add(condition.getId())) {
                throw new IllegalStateException(
                        "Rank condition id is duplicated. conditionId=%s".formatted(condition.getId()));
            }

            // The unit is written into the requirement of a rank, which is a localization
            // payload of its own: a plain word in there cannot be resolved and would reach
            // the player as the key itself.
            if (!condition.getUnit().startsWith("i18n.")) {
                throw new IllegalStateException("The unit of a rank condition must be a localization key. conditionId=%s, unit=%s"
                        .formatted(condition.getId(), condition.getUnit()));
            }

            int previousRank = 0;
            BigNumber previousRequired = null;
            for (RankLevel level : condition.getRanks()) {
                if (level.getRank() <= previousRank) {
                    throw new IllegalStateException("Rank numbers of a condition must go up. conditionId=%s, rank=%s"
                            .formatted(condition.getId(), level.getRank()));
                }
                previousRank = level.getRank();

                if (previousRequired != null && level.getRequired().lessThan(previousRequired)) {
                    throw new IllegalStateException("A rank must ask for no less than the rank before it. conditionId=%s, rank=%s"
                            .formatted(condition.getId(), level.getRank()));
                }
                previousRequired = level.getRequired();
            }
        }
    }

}
