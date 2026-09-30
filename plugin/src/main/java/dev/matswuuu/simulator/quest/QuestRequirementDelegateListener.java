package dev.matswuuu.simulator.quest;

import com.google.common.collect.Table;
import dev.matswuuu.simulator.battlepass.BattlePassRequirementContext;
import dev.matswuuu.simulator.battlepass.BattlePassService;
import dev.matswuuu.simulator.battlepass.PlayerBattlePassStore;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuest;
import dev.matswuuu.simulator.battlepass.config.BattlePassQuestCategory;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.listener.AbstractRequirementListener;

import java.util.ArrayList;
import java.util.Collection;

public class QuestRequirementDelegateListener
        implements AbstractRequirementListener.Delegate<QuestRequirementContext> {

    @Override
    public Collection<Requirement> getRequirements(QuestRequirementContext context) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        PlayerQuestStore questStore = simulatorPlayer.getQuestStore();

        Collection<Requirement> requirements = new ArrayList<>();
        for (QuestData quest : questStore.getQuests().values()) {
            requirements.addAll(quest.getRequirements());
        }

        return requirements;
    }

    @Override
    public void addProgress(QuestRequirementContext context,
                            Requirement requirement,
                            BigNumber count) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        QuestData quest = context.getQuest();
        PlayerQuestStore questStore = simulatorPlayer.getQuestStore();
        questStore.getQuest(quest.getId())
                .ifPresent(questData -> questData.addProgress(quest.getId(), count));
    }

}
