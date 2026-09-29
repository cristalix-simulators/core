package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.context.RebirthRequirementContext;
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

    private OpenRebirthMenuPayload.Requirement to(RebirthRequirementContext context,
                                                  Requirement requirement) {
        Description description = requirementService.getDescription(context, requirement);

        var r = new OpenRebirthMenuPayload.Requirement();
        r.setDisplayName(description.getDisplayName());
        r.setDetails(description.getInfo());
        r.setProgress(requirementService.getRequirementProgress(context, requirement));
        return r;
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
        Description description = rewardService.getDescription(target, previousReward, reward);

        var u = new OpenRebirthMenuPayload.Reward();
        u.setDisplayName(description.getDisplayName());
        u.setDisplayValue(description.getInfo());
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
                    payload.setMainRequirement(to(context, rebirthLevel.getMainRequirement()));
                    payload.setRequirements(rebirthLevel.getSubrequirements().stream()
                            .map(requirement -> to(context, requirement))
                            .toList());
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
