package dev.matswuuu.simulator.requirement.handler.rebirth;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.rebirth.RebirthRequirement;
import dev.matswuuu.simulator.requirement.handler.BigNumberRequirementHandler;

public class RebirthRequirementHandler
        extends BigNumberRequirementHandler<PlayerRequirementContext, RebirthRequirement> {

    @Override
    public BigNumber getCompleted(PlayerRequirementContext context,
                                  RebirthRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        PlayerRebirthStore rebirthStore = target.getRebirthStore();
        return new BigNumber(rebirthStore.getRebirth());
    }

    @Override
    public RequirementDescription getDescription(PlayerRequirementContext context,
                                      RebirthRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        PlayerRebirthStore rebirthStore = target.getRebirthStore();
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REBIRTH_REQUIREMENT_REBIRTH))
                .build();
    }

}
