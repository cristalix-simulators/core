package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.listener.AbstractRequirementListener;

import java.util.Collection;
import java.util.Collections;

public class GuideRequirementDelegateListener
        implements AbstractRequirementListener.Delegate<GuideRequirementContext> {

    private final GuideService guideService;

    public GuideRequirementDelegateListener(GuideService guideService) {
        this.guideService = guideService;
    }

    @Override
    public Collection<Requirement> getRequirements(GuideRequirementContext context) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        GuideState guideState = simulatorPlayer.getGuideState();
        if (guideState.isCompleted()) {
            return Collections.emptyList();
        }
        return guideService.getStage(guideState.getCurrentStageId())
                .map(stage -> stage.getRequirements().stream()
                        .map(GuideRequirement::getRequirement)
                        .toList()
                )
                .orElse(Collections.emptyList());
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
