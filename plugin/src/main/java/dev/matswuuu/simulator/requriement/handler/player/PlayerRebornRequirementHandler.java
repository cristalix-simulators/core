package dev.matswuuu.simulator.requriement.handler.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.config.RebornRequirement;
import dev.matswuuu.simulator.requriement.context.PlayerRequirementContext;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class PlayerRebornRequirementHandler
        implements RequirementHandler<PlayerRequirementContext, RebornRequirement> {

    @Override
    public BigNumber getRequired(RebornRequirement requirement) {
        return new BigNumber(Math.max(1, requirement.getTimes()));
    }

    @Override
    public BigNumber getCompleted(PlayerRequirementContext context,
                                  RebornRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        return new BigNumber(target.getRebirth());
    }

    @Override
    public Description getDescription(PlayerRequirementContext context,
                                      RebornRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        return Description.builder()
                .displayName("Перерождение")
                .info("Перерождение %s из %s".formatted(
                        target.getRebirth(), Math.max(1, requirement.getTimes())))
                .build();
    }

}
