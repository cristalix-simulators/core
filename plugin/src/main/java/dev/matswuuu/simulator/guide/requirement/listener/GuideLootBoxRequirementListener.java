package dev.matswuuu.simulator.guide.requirement.listener;

import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.requirement.OpenLootBoxRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.RequirementListener;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.requriement.config.Requirement;

public class GuideLootBoxRequirementListener implements RequirementListener<SimulatorPlayer> {

    private final GuideService guideService;

    public GuideLootBoxRequirementListener(GuideService guideService) {
        this.guideService = guideService;
    }

    @Override
    public void onCompleted(SimulatorPlayer target, Class<? extends Requirement> targetRequirement, Context context) {
        if (targetRequirement != OpenLootBoxRequirement.class) {
            return;
        }
        String lootBoxId = context.getData(OpenLootBoxRequirement.LOOT_BOX_ID);
        BigNumber count = context.getData(OpenLootBoxRequirement.COUNT);
        if (lootBoxId == null || count == null) {
            return;
        }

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
