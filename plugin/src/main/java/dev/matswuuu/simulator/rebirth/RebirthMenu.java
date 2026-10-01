package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.reward.RewardDescription;
import dev.matswuuu.simulator.util.Description;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.reward.RewardService;
import dev.matswuuu.simulator.reward.config.Reward;

public class RebirthMenu {

    private final RebirthService rebirthService;
    private final RequirementService requirementService;
    private final MessageService messageService;

    public RebirthMenu(RebirthService rebirthService,
                       RequirementService requirementService,
                       MessageService messageService) {
        this.rebirthService = rebirthService;
        this.requirementService = requirementService;
        this.messageService = messageService;
    }

    private OpenRebirthMenuPayload.Reward to(SimulatorPlayer target,
                                              Reward reward) {
        Reward previousReward = rebirthService.getRebirthLevel(target.getRebirth())
                .flatMap(rebirthLevelProperties -> rebirthLevelProperties.getRewards().stream()
                        .filter(v -> v.isAncestorTo(reward))
                        .findFirst()
                )
                .orElse(null);

        RewardService rewardService = rebirthService.getRewardService();
        RewardDescription description = rewardService.getDescription(target, previousReward, reward);

        var u = new OpenRebirthMenuPayload.Reward();
        u.setDescription(description);
        return u;
    }

    public void open(SimulatorPlayer simulatorPlayer) {
        int currentRebirth = simulatorPlayer.getRebirth();
        int nextRebirth = currentRebirth + 1;

        var payload = new OpenRebirthMenuPayload();
        rebirthService.getRebirthLevel(nextRebirth).ifPresentOrElse(
                rebirthLevel -> {
                    RebirthRequirementContext context = new RebirthRequirementContext(simulatorPlayer, rebirthLevel);
                    payload.setCurrentRebirth(currentRebirth);
                    payload.setApproximateRebirthLeftMillis(rebirthService.getApproximateRebirthTime(simulatorPlayer));
                    payload.setMainRequirement(requirementService.getRequirementData(context, rebirthLevel.getMainRequirement()));
                    payload.setRequirements(requirementService.getRequirementsData(context, rebirthLevel.getSubrequirements()));
                    payload.setRewards(rebirthLevel.getRewards().stream()
                            .map(reward -> to(simulatorPlayer, reward))
                            .toList());
                },
                () -> {
                    payload.setCurrentRebirth(OpenRebirthMenuPayload.MAX_REBIRTH);
                }
        );

        messageService.send(simulatorPlayer.getPlayer(), "sim:rebirth-m-op", payload);
    }

}
