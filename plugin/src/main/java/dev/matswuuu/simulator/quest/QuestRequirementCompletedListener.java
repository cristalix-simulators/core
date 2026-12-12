package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.config.QuestBranchDefinition;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.CompleteQuestRequirement;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.StatReward;
import dev.matswuuu.simulator.requirement.RequirementCompletedListener;
import dev.matswuuu.simulator.requirement.config.Requirement;

import java.util.Map;
import java.util.Optional;

/**
 * Pays out a quest the moment its last outstanding requirement is satisfied.
 *
 * <p>Driven by the crossing reported by {@code AbstractRequirementListener}, so it runs once per
 * quest that finishes rather than once per credit: a requirement already past its target does not
 * cross again, which is what keeps a repeatable step from paying twice.
 *
 * <p>Completion is read through {@link QuestService#isCompleted} rather than decided here, so the
 * HUD row, the branch gate and this payout cannot come to disagree about what "finished" means.
 *
 * <p>Rewards are taken from the held {@link QuestData}, whose list was copied from config when the
 * quest was accepted, so a reload that changes or drops the reward does not silently change what an
 * already-accepted quest pays. The display name is the exception and is read live, because
 * {@code QuestData} does not carry one; it falls back to the quest id rather than throwing, because
 * this runs inside whatever credited the requirement and a config entry deleted on reload must not
 * take that unrelated action down with it.
 */
public class QuestRequirementCompletedListener implements RequirementCompletedListener<QuestRequirementContext> {

    private final QuestService questService;
    private final RewardService rewardService;
    private final RequirementService requirementService;

    public QuestRequirementCompletedListener(QuestService questService,
                                             RewardService rewardService,
                                             RequirementService requirementService) {
        this.questService = questService;
        this.rewardService = rewardService;
        this.requirementService = requirementService;
    }

    @Override
    public void onRequirementCompleted(QuestRequirementContext context, Requirement requirement) {
        QuestData quest = context.getQuest();
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        if (!questService.isCompleted(simulatorPlayer, quest)) {
            return;
        }

        String questId = quest.getId();
        QuestDefinition questDefinition = questService.getQuestDefinition(questId).orElse(null);

        NotificationService.success(
                simulatorPlayer,
                SimulatorI18n.QUEST_REWARD_RECEIVED,
                questDefinition == null ? questId : questDefinition.getDisplayName()
        );
        // Stat rewards are not handed here: they come from QuestStatProvider, which follows the
        // finished quests and so outlives the session. Granting them as well would stack them on it.
        rewardService.reward(
                quest.getRewards().stream().filter(reward -> !(reward instanceof StatReward)).toList(),
                simulatorPlayer
        );
        questService.refreshStats(simulatorPlayer);

        String branchId = questService.getQuestBranchByQuestId(questId)
                .map(QuestBranchDefinition::getId)
                .orElse("");

        // The quest's id rather than the QuestData itself: every listener reads this key as a String,
        // so handing over the record would hand the reader a ClassCastException instead of an id.
        // The count is published as a BigNumber because that is what the listeners credit with, and a
        // finished quest is worth one no matter how many requirements it took to finish.
        requirementService.callListeners(
                simulatorPlayer,
                CompleteQuestRequirement.class,
                new RequirementListener.Context(Map.of(
                        CompleteQuestRequirement.BRANCH_ID, branchId,
                        CompleteQuestRequirement.QUEST_ID, questId,
                        CompleteQuestRequirement.QUANTITY, new BigNumber(1)
                ))
        );
    }

}
