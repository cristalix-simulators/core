package dev.matswuuu.simulator.requirement.handler.rebirth;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.rebirth.RebornRequirement;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.util.Description;
import dev.matswuuu.simulator.requirement.handler.AbstractRequirementHandler;

public class RebornRequirementHandler
        extends AbstractRequirementHandler<PlayerRequirementContext, RebornRequirement> {

    @Override
    public BigNumber getRequired(RebornRequirement requirement) {
        return new BigNumber(requirement.getTimes());
    }

    @Override
    public Description getDescription(PlayerRequirementContext context,
                                      RebornRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        return Description.builder()
                .displayName("Переродитесь")
                .info("Переродитесь %s из %s".formatted(
                        target.getRebirth(), Math.max(1, requirement.getTimes())))
                .build();
    }

}
