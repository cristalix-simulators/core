package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.listener.AbstractRequirementListener;

import java.util.Collection;
import java.util.Collections;

public class QuestRequirementDelegateListener
        implements AbstractRequirementListener.Delegate<QuestRequirementContext> {

    /**
     * Offers the requirements of the quest this context carries, and nothing else.
     *
     * <p>The offer has to be scoped to that quest: {@code AbstractRequirementListener#onCompleted}
     * hands one context to every matching requirement found here, and {@link #addProgress} credits
     * {@code context.getQuest()}. Offering another held quest's requirements would therefore write
     * their ids into this quest's progress map and leave that quest where it was.
     *
     * <p>A context with no quest offers nothing. {@code QuestMenu} and {@code QuestHudProvider} both
     * build one with {@code orElse(null)} for a quest the player does not hold, and
     * {@link #addProgress} could credit nothing for it.
     */
    @Override
    public Collection<Requirement> getRequirements(QuestRequirementContext context) {
        QuestData quest = context.getQuest();
        if (quest == null) {
            return Collections.emptyList();
        }
        return quest.getRequirements();
    }

    /**
     * Records progress against the store's copy of the quest the context is for, so a quest the
     * player no longer holds records nothing.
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
