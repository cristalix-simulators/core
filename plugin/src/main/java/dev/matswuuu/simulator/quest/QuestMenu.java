package dev.matswuuu.simulator.quest;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.payload.QuestMenuPayload;
import dev.matswuuu.simulator.requriement.RequirementService;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.requriement.context.QuestRequirementContext;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.util.Description;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class QuestMenu {

    private final QuestService questService;
    private final RequirementService requirementService;
    private final RewardService rewardService;
    private final MessageService messageService;

    public QuestMenu(QuestService questService,
                     RequirementService requirementService,
                     RewardService rewardService,
                     MessageService messageService) {
        this.questService = questService;
        this.requirementService = requirementService;
        this.rewardService = rewardService;
        this.messageService = messageService;
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        List<QuestMenuPayload.QuestBranch> branches = new ArrayList<>();
        for (QuestBranch branch : questService.getBranches()) {
            Map<String, QuestMenuPayload.QuestData> quests = new LinkedHashMap<>();
            if (branch.getQuests() != null) {
                for (QuestData quest : branch.getQuests()) {
                    if (quest == null || quest.getId() == null) {
                        continue;
                    }
                    List<QuestMenuPayload.Requirement> requirements = new ArrayList<>();
                    QuestRequirementContext context = new QuestRequirementContext(simulatorPlayer, branch, quest);
                    if (quest.getRequirements() != null) {
                        for (Requirement requirement : quest.getRequirements()) {
                            if (requirement == null) {
                                continue;
                            }
                            Description description = requirementService.getDescription(context, requirement);
                            double progress = requirementService.getRequirementProgress(context, requirement);
                            requirements.add(new QuestMenuPayload.Requirement(description, progress));
                        }
                    }
                    List<QuestMenuPayload.Reward> rewards = new ArrayList<>();
                    if (quest.getRewards() != null) {
                        for (Reward reward : quest.getRewards()) {
                            if (reward == null) {
                                continue;
                            }
                            Description description = rewardService.getDescription(simulatorPlayer, null, reward);
                            rewards.add(new QuestMenuPayload.Reward(description));
                        }
                    }
                    quests.put(quest.getId(), new QuestMenuPayload.QuestData(
                            quest.getId(),
                            requirements,
                            rewards
                    ));
                }
            }
            branches.add(new QuestMenuPayload.QuestBranch(
                    branch.getId(),
                    branch.getDisplayName(),
                    quests
            ));
        }
        messageService.send(simulatorPlayer.getPlayer(), QuestMenuPayload.OPEN_MENU, new QuestMenuPayload(branches));
    }

}
