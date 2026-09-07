package dev.matswuuu.simulator.guide.requirement.listener;

import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.requirement.AwakeObjectRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.RequirementListener;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.requriement.config.Requirement;

public class GuideAwakeRequirementListener implements RequirementListener<SimulatorPlayer> {

    private final GuideService guideService;

    public GuideAwakeRequirementListener(GuideService guideService) {
        this.guideService = guideService;
    }

    @Override
    public void onCompleted(SimulatorPlayer target, Class<? extends Requirement> targetRequirement, Context context) {
        if (targetRequirement != AwakeObjectRequirement.class) {
            return;
        }
        String objectType = context.getData(AwakeObjectRequirement.OBJECT_TYPE);
        BigNumber awakeCount = context.getData(AwakeObjectRequirement.AWAKE_COUNT);
        if (objectType == null || awakeCount == null) {
            return;
        }

        GuideState guideState = target.getGuideState();
        guideService.getStage(guideState.getCurrentStageId()).ifPresent(stage -> {
            for (Requirement requirement : stage.getRequirements()) {
                if (!(requirement instanceof AwakeObjectRequirement awakeRequirement)) continue;
                if (!awakeRequirement.getObjectType().equals(objectType)) continue;

                guideState.addProgress(awakeRequirement.getId(), awakeCount);
            }
        });
    }

}
