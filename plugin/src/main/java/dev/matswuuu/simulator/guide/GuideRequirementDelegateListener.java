package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.listener.AbstractRequirementListener;

import java.util.Collection;
import java.util.List;

/**
 * Credits progress to the current requirement of the guide only, so a requirement cannot be progressed before the
 * previous ones of its stage are completed.
 */
public class GuideRequirementDelegateListener
        implements AbstractRequirementListener.Delegate<GuideRequirementContext> {

    private final GuideService guideService;

    public GuideRequirementDelegateListener(GuideService guideService) {
        this.guideService = guideService;
    }

    @Override
    public Collection<Requirement> getRequirements(GuideRequirementContext context) {
        return guideService.getCurrentRequirement(context.getSimulatorPlayer())
                .map(GuideRequirement::getRequirement)
                .map(List::of)
                .orElse(List.of());
    }

    @Override
    public void addProgress(GuideRequirementContext context,
                            Requirement requirement,
                            BigNumber count) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        GuideState guideState = simulatorPlayer.getGuideState();
        guideState.addProgress(requirement.getId(), count);
    }

}
