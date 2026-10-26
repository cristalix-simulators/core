package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.requirement.RequirementCompletedListener;
import dev.matswuuu.simulator.requirement.config.Requirement;

/**
 * Moves the guide on the moment its current requirement is completed, rather than on the next periodic update, so
 * the stage handlers switch to the following requirement and a completed stage transitions without a delay.
 */
public class GuideRequirementCompletedListener implements RequirementCompletedListener<GuideRequirementContext> {

    private final GuideService guideService;

    public GuideRequirementCompletedListener(GuideService guideService) {
        this.guideService = guideService;
    }

    @Override
    public void onRequirementCompleted(GuideRequirementContext context, Requirement requirement) {
        guideService.nextStage(context.getSimulatorPlayer());
    }

}
