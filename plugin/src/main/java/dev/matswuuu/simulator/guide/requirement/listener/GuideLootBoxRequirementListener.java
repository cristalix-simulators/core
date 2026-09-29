package dev.matswuuu.simulator.guide.requirement.listener;

import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.requirement.OpenLootBoxRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementListener;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.context.GuideRequirementContext;

public class GuideLootBoxRequirementListener implements RequirementListener<GuideRequirementContext> {

    private final GuideService guideService;

    public GuideLootBoxRequirementListener(GuideService guideService) {
        this.guideService = guideService;
    }

    @Override
    public void onCompleted(GuideRequirementContext context, Class<? extends Requirement> targetRequirement, Context listenerContext) {
        if (targetRequirement != OpenLootBoxRequirement.class) {
            return;
        }
        String lootBoxId = listenerContext.getData(OpenLootBoxRequirement.LOOT_BOX_ID);
        BigNumber count = listenerContext.getData(OpenLootBoxRequirement.COUNT);
        if (lootBoxId == null || count == null) {
            return;
        }

        SimulatorPlayer target = context.getSimulatorPlayer();
        GuideState guideState = target.getGuideState();
        guideService.getStage(guideState.getCurrentStageId()).ifPresent(stage -> {
            for (Requirement requirement : stage.getRequirements()) {
                if (!(requirement instanceof OpenLootBoxRequirement lootBoxRequirement)) continue;
                if (!lootBoxRequirement.getLootBoxId().equals(lootBoxId)) continue;

                guideState.addProgress(lootBoxRequirement.getId(), count);
            }
        });
    }

}
