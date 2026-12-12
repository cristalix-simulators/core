package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.reward.config.StatReward;
import dev.matswuuu.simulator.stat.Stat;
import dev.matswuuu.simulator.stat.StatProvider;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * The stat rewards of every finished quest of a player. They follow the stored quests, so they come back after a
 * rejoin the same way the stats of the rebirth levels do.
 *
 * <p>The list is built once and rebuilt only when a quest is finished: every recalculation of a stat asks every
 * provider, and finding the finished quests reads the progress of each of their requirements.
 */
@Slf4j
public final class QuestStatProvider implements StatProvider {

    private final SimulatorPlayer simulatorPlayer;
    private final QuestService questService;
    private List<Stat> stats = List.of();

    QuestStatProvider(SimulatorPlayer simulatorPlayer, QuestService questService) {
        this.simulatorPlayer = simulatorPlayer;
        this.questService = questService;
    }

    @Override
    public Collection<Stat> getStats() {
        return stats;
    }

    void refresh() {
        List<Stat> collected = new ArrayList<>();
        for (QuestData quest : simulatorPlayer.getQuestStore().getQuests().values()) {
            try {
                if (quest.getRewards() == null || !questService.isCompleted(simulatorPlayer, quest)) {
                    continue;
                }
                for (Reward reward : quest.getRewards()) {
                    if (reward instanceof StatReward statReward && statReward.getStat() != null) {
                        collected.add(statReward.getStat().copy());
                    }
                }
            } catch (RuntimeException e) {
                log.warn("Could not read the stat rewards of a quest. playerId={}, questId={}",
                        simulatorPlayer.getId(), quest.getId(), e);
            }
        }
        stats = List.copyOf(collected);
    }

}
