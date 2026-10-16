package dev.matswuuu.simulator.rebirth.talent;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthTalentNode;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.reward.config.StatReward;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatProvider;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Stat bonuses of purchased rebirth talent nodes.
 *
 * <p>A node holds a single reward list no matter how many ranks it has, and every bought rank
 * grants that list once more, so a node at rank R contributes its stat rewards R times. The
 * provider multiplies each configured stat by the stored rank instead of registering a new
 * {@link StatProvider} per rank: the bonus follows upgrades and resets through the store, and
 * rejoining the server computes the same value as the session that bought the ranks.
 *
 * <p>The config is read on every call, so a reload takes effect without re-registering the
 * provider. Copies are handed out rather than the configured instances, so scaling a value never
 * writes back into the shared config.
 */
public class RebirthTalentStatProvider implements StatProvider {

    private final PlayerRebirthStore rebirthStore;
    private final ConfigSupplier<RebirthConfig> rebirthConfig;

    public RebirthTalentStatProvider(PlayerRebirthStore rebirthStore,
                                     ConfigSupplier<RebirthConfig> rebirthConfig) {
        this.rebirthStore = rebirthStore;
        this.rebirthConfig = rebirthConfig;
    }

    @Override
    public Collection<Stat> getStats() {
        Map<String, Integer> ranks = rebirthStore.getRanks();
        if (ranks.isEmpty()) {
            return List.of();
        }
        Map<String, RebirthTalentNode> nodes = rebirthConfig.get().getTalentNodes();
        if (nodes == null || nodes.isEmpty()) {
            return List.of();
        }

        Collection<Stat> stats = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : ranks.entrySet()) {
            RebirthTalentNode node = nodes.get(entry.getKey());
            if (node == null || node.getRewards() == null) {
                continue;
            }
            int rank = entry.getValue();
            if (rank <= 0) {
                continue;
            }
            for (Reward reward : node.getRewards()) {
                if (reward instanceof StatReward statReward && statReward.getStat() != null) {
                    Stat stat = statReward.getStat().copy();
                    stat.setValue(statReward.getStat().getValue() * rank);
                    stats.add(stat);
                }
            }
        }
        return stats;
    }
}
