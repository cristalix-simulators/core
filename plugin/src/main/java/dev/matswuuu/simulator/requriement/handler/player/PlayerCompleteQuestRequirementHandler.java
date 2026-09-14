package dev.matswuuu.simulator.requriement.handler.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.quest.QuestBranch;
import dev.matswuuu.simulator.quest.QuestService;
import dev.matswuuu.simulator.requriement.config.CompleteQuestRequirement;
import dev.matswuuu.simulator.requriement.context.PlayerRequirementContext;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class PlayerCompleteQuestRequirementHandler
        implements RequirementHandler<PlayerRequirementContext, CompleteQuestRequirement> {

    private final QuestService questService;

    public PlayerCompleteQuestRequirementHandler(QuestService questService) {
        this.questService = questService;
    }

    @Override
    public BigNumber getRequired(CompleteQuestRequirement requirement) {
        return new BigNumber(Math.max(1, requirement.getQuantity()));
    }

    @Override
    public BigNumber getCompleted(PlayerRequirementContext context,
                                  CompleteQuestRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        return new BigNumber(questService.countCompleted(target, requirement.getBranchId()));
    }

    @Override
    public Description getDescription(PlayerRequirementContext context,
                                      CompleteQuestRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        String displayName = questService.getBranch(requirement.getBranchId())
                .map(QuestBranch::getDisplayName)
                .orElse(requirement.getBranchId());
        long completed = questService.countCompleted(target, requirement.getBranchId());
        return Description.builder()
                .displayName("Выполните %s квестов ветки «%s»".formatted(
                        Math.max(1, requirement.getQuantity()), displayName))
                .info("Выполнено %s из %s".formatted(
                        completed, Math.max(1, requirement.getQuantity())))
                .build();
    }

}
