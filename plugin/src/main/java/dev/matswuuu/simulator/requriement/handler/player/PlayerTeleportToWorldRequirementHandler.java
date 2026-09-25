package dev.matswuuu.simulator.requriement.handler.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.config.TeleportToWorldRequirement;
import dev.matswuuu.simulator.requriement.context.RequirementContext;
import dev.matswuuu.simulator.requriement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.util.Description;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;

public class PlayerTeleportToWorldRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, TeleportToWorldRequirement> {

    private final SimulatorWorldService worldService;

    public PlayerTeleportToWorldRequirementHandler(SimulatorWorldService worldService) {
        this.worldService = worldService;
    }

    @Override
    public BigNumber getRequired(TeleportToWorldRequirement requirement) {
        return new BigNumber(1);
    }

    @Override
    public Description getDescription(RequirementContext context,
                                      TeleportToWorldRequirement requirement) {
        String displayName = worldService.getWorld(requirement.getWorldName())
                .map(SimulatorWorld::getDisplayName)
                .orElse(requirement.getWorldName());
        return Description.builder()
                .displayName("Посетите мир «%s»".formatted(displayName))
                .info("Телепортируйтесь в мир %s".formatted(displayName))
                .build();
    }

}
