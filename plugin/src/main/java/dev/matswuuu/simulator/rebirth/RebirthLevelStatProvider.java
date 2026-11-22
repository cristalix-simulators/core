package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.reward.config.StatReward;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatProvider;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Stat bonuses of the player's current rebirth level.
 *
 * <p>Rebirth level stat rewards are absolute: each level holds the full bonus for that level,
 * so only the level matching the stored rebirth contributes and earlier levels do not stack.
 * This is what the rebirth menu shows as {@code current → next}.
 *
 * <p>The config and the store are read on every call, so a reload or a rebirth change (including
 * {@code /rebirth set}) takes effect without re-registering the provider. Copies are handed out
 * rather than the configured instances, so the shared config is never exposed for mutation.
 */
public class RebirthLevelStatProvider implements StatProvider {

    private final PlayerRebirthStore rebirthStore;
    private final ConfigSupplier<RebirthConfig> rebirthConfig;

    public RebirthLevelStatProvider(PlayerRebirthStore rebirthStore,
                                    ConfigSupplier<RebirthConfig> rebirthConfig) {
        this.rebirthStore = rebirthStore;
        this.rebirthConfig = rebirthConfig;
    }

    @Override
    public Collection<Stat> getStats() {
        int rebirth = rebirthStore.getRebirth();
        if (rebirth <= 0) {
            return List.of();
        }
        Map<Integer, RebirthLevelProperties> levels = rebirthConfig.get().getLevels();
        if (levels == null) {
            return List.of();
        }
        RebirthLevelProperties level = levels.get(rebirth);
        if (level == null || level.getRewards() == null) {
            return List.of();
        }

        Collection<Stat> stats = new ArrayList<>();
        for (Reward reward : level.getRewards()) {
            if (reward instanceof StatReward statReward && statReward.getStat() != null) {
                stats.add(statReward.getStat().copy());
            }
        }
        return stats;
    }
}
