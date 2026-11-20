package dev.matswuuu.simulator.requirement.handler.world;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.world.TeleportToWorldRequirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;

public class TeleportToWorldRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, TeleportToWorldRequirement> {

    private final SimulatorWorldService worldService;

    public TeleportToWorldRequirementHandler(SimulatorWorldService worldService) {
        this.worldService = worldService;
    }

    @Override
    public BigNumber getRequired(TeleportToWorldRequirement requirement) {
        return new BigNumber(1);
    }

    @Override
    public RequirementDescription getDescription(RequirementContext context,
                                      TeleportToWorldRequirement requirement) {
        String displayName = worldService.getWorld(requirement.getWorldName())
                .map(SimulatorWorld::getDisplayName)
                .orElse(requirement.getWorldName());
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_TELEPORT_TO_WORLD, displayName))
                .build();
    }

}
