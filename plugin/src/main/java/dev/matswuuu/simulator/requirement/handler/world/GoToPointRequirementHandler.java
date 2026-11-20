package dev.matswuuu.simulator.requirement.handler.world;

import dev.matswuuu.simulator.guide.TargetProvider;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.world.GoToPointRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;

public class GoToPointRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, GoToPointRequirement>
        implements TargetProvider<GoToPointRequirement> {

    private final SimulatorWorldService worldService;

    public GoToPointRequirementHandler(SimulatorWorldService worldService) {
        this.worldService = worldService;
    }

    @Override
    public BigNumber getRequired(GoToPointRequirement requirement) {
        return new BigNumber(1);
    }

    @Override
    public RequirementDescription getDescription(RequirementContext context,
                                                 GoToPointRequirement requirement) {
        Location location = getTargetLocation(requirement);
        SimulatorWorld simulatorWorld = worldService.requireWorld(location.getWorld());

        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_GO_TO_POINT))
//                .info("<мир> <x> <y> <z>")
                .build();
    }

    @Override
    public Location getTargetLocation(GoToPointRequirement requirement) {
        return worldService.requireLocation(requirement.getPointName());
    }

}
