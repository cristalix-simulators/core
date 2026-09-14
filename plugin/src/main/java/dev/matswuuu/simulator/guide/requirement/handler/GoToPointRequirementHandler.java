package dev.matswuuu.simulator.guide.requirement.handler;

import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.TargetProvider;
import dev.matswuuu.simulator.guide.requirement.GoToPointRequirement;
import dev.matswuuu.simulator.guide.requirement.InteractEntityRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.context.GuideRequirementContext;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;

import java.util.Optional;

public class GoToPointRequirementHandler implements
        RequirementHandler<GuideRequirementContext, GoToPointRequirement>,
        TargetProvider<GoToPointRequirement> {

    private final SimulatorWorldService worldService;

    public GoToPointRequirementHandler(SimulatorWorldService worldService) {
        this.worldService = worldService;
    }

    @Override
    public BigNumber getRequired(GoToPointRequirement requirement) {
        return new BigNumber(1);
    }

    @Override
    public BigNumber getCompleted(GuideRequirementContext context,
                                  GoToPointRequirement requirement) {
        SimulatorPlayer target = context.getPlayer();
        GuideState guideState = target.getGuideState();
        return guideState.getProgress(requirement.getPointName());
    }

    @Override
    public Description getDescription(GuideRequirementContext context,
                                      GoToPointRequirement requirement) {
        Location location = getTargetLocation(requirement);
        SimulatorWorld simulatorWorld = worldService.requireWorld(location.getWorld());

        return Description.builder()
                .displayName("дойти до")
                .info("<мир> <x> <y> <z>")
                .build();
    }

    @Override
    public Location getTargetLocation(GoToPointRequirement requirement) {
        return worldService.requireLocation(requirement.getPointName());
    }

}
