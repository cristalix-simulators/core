package dev.matswuuu.simulator.requriement.handler.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;
import dev.matswuuu.simulator.requriement.context.PlayerRequirementContext;
import dev.matswuuu.simulator.util.Description;
import dev.matswuuu.simulator.requriement.config.RebirthRequirement;
import dev.matswuuu.simulator.requriement.handler.BigNumberRequirementHandler;

public class PlayerRebirthRequirementHandler
        extends BigNumberRequirementHandler<PlayerRequirementContext, RebirthRequirement> {

    @Override
    public BigNumber getCompleted(PlayerRequirementContext context,
                                  RebirthRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        PlayerRebirthStore rebirthStore = target.getRebirthStore();
        return new BigNumber(rebirthStore.getRebirth());
    }

    @Override
    public Description getDescription(PlayerRequirementContext context,
                                      RebirthRequirement requirement) {
        SimulatorPlayer target = context.getSimulatorPlayer();
        PlayerRebirthStore rebirthStore = target.getRebirthStore();
        return Description.builder()
                .displayName("Перерождение")
                .info("Перерождение %s из %s".formatted(
                        rebirthStore.getRebirth(), requirement.getValue().getFormatted()))
                .build();
    }

}
