package dev.matswuuu.simulator.quest;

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

    /**
     * Records progress against the quest the context is for.
     *
     * <p>The key is the requirement id, not the quest id: {@code QuestData#requirementsProgress} is
     * read back by {@code QuestRequirementContext.HANDLER#getCompleted} under
     * {@code requirement.getId()}, so a quest id would park progress nothing can ever look up.
     * {@code GuideRequirementDelegateListener} writes the requirement id for the same reason.
     */
    @Override
    public void addProgress(QuestRequirementContext context,
                            Requirement requirement,
                            BigNumber count) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        QuestData quest = context.getQuest();
        PlayerQuestStore questStore = simulatorPlayer.getQuestStore();
        questStore.getQuest(quest.getId())
                .ifPresent(questData -> questData.addProgress(requirement.getId(), count));
    }

}
