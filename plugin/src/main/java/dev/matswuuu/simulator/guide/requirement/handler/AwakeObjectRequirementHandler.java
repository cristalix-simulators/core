package dev.matswuuu.simulator.guide.requirement.handler;

import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.requirement.AwakeObjectRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.context.GuideRequirementContext;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class AwakeObjectRequirementHandler implements RequirementHandler<GuideRequirementContext, AwakeObjectRequirement> {

    @Override
    public BigNumber getRequired(AwakeObjectRequirement requirement) {
        return requirement.getCount();
    }

    @Override
    public BigNumber getCompleted(GuideRequirementContext context,
                                  AwakeObjectRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        GuideState guideState = target.getGuideState();
        return guideState.getProgress(requirement.getId());
    }

    @Override
    public Description getDescription(GuideRequirementContext context,
                                      AwakeObjectRequirement requirement) {
        return Description.builder()
                .displayName("Пробудите " + requirement.getObjectType())
                .info("Пробудите " + requirement.getObjectType())
                .build();
    }

}
