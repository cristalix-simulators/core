package dev.matswuuu.simulator.guide.requirement.listener;

import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.requirement.AwakeObjectRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementListener;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.context.GuideRequirementContext;

public class GuideAwakeRequirementListener implements RequirementListener<GuideRequirementContext> {

    private final GuideService guideService;

    public GuideAwakeRequirementListener(GuideService guideService) {
        this.guideService = guideService;
    }

    @Override
    public void onCompleted(GuideRequirementContext context, Class<? extends Requirement> targetRequirement, Context listenerContext) {
        if (targetRequirement != AwakeObjectRequirement.class) {
            return;
        }
        String objectType = listenerContext.getData(AwakeObjectRequirement.OBJECT_TYPE);
        BigNumber awakeCount = listenerContext.getData(AwakeObjectRequirement.AWAKE_COUNT);
        if (objectType == null || awakeCount == null) {
            return;
        }

        SimulatorPlayer target = context.getSimulatorPlayer();
        GuideState guideState = target.getGuideState();
        guideService.getStage(guideState.getCurrentStageId()).ifPresent(stage -> {
            for (Requirement requirement : stage.getRequirements()) {
                if (!(requirement instanceof AwakeObjectRequirement awakeRequirement)) continue;
                if (!objectType.equals(awakeRequirement.getObjectType())) continue;

                guideState.addProgress(awakeRequirement.getId(), awakeCount);
            }
        });
    }

}
