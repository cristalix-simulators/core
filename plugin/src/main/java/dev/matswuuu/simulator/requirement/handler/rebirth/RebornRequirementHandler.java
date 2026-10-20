package dev.matswuuu.simulator.requirement.handler.rebirth;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.rebirth.RebornRequirement;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.handler.AbstractRequirementHandler;

public class RebornRequirementHandler
        extends AbstractRequirementHandler<PlayerRequirementContext, RebornRequirement> {

    @Override
    public BigNumber getRequired(RebornRequirement requirement) {
        return new BigNumber(requirement.getTimes());
    }

    @Override
    public RequirementDescription getDescription(PlayerRequirementContext context,
                                      RebornRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REBIRTH_REQUIREMENT_REBORN))
                .build();
    }

}
