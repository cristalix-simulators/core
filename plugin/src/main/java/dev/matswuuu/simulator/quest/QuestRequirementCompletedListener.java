package dev.matswuuu.simulator.quest;

import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.config.QuestDefinition;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.requirement.RequirementCompletedListener;
import dev.matswuuu.simulator.requirement.config.Requirement;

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

    public QuestRequirementCompletedListener(QuestService questService,
                                             RewardService rewardService) {
        this.questService = questService;
        this.rewardService = rewardService;
    }

    @Override
    public void onRequirementCompleted(QuestRequirementContext context, Requirement requirement) {
        QuestData quest = context.getQuest();
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        if (!questService.isCompleted(simulatorPlayer, quest)) {
            return;
        }

        String displayName = questService.getQuestDefinition(quest.getId())
                .map(QuestDefinition::getDisplayName)
                .orElse(quest.getId());
        NotificationService.success(simulatorPlayer, "§7Вы получили награду за выполнение задания §a«%s»§r", displayName);
        rewardService.reward(quest, simulatorPlayer);
    }

}