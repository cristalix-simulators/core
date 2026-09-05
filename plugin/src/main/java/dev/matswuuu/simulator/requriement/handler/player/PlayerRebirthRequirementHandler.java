package dev.matswuuu.simulator.requriement.handler.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;
import dev.matswuuu.simulator.requriement.Description;
import dev.matswuuu.simulator.requriement.PlayerRequirementContext;
import dev.matswuuu.simulator.requriement.config.RebirthRequirement;
import dev.matswuuu.simulator.requriement.handler.BigNumberRequirementHandler;

public class PlayerRebirthRequirementHandler extends BigNumberRequirementHandler<
        PlayerRequirementContext<SimulatorPlayer>,
        RebirthRequirement> {

    @Override
    protected BigNumber getValue(PlayerRequirementContext<SimulatorPlayer> context,
                                 RebirthRequirement requirement) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        PlayerRebirthStore rebirthStore = simulatorPlayer.getRebirthStore();
        return new BigNumber(rebirthStore.getRebirth());
    }

    @Override
    public Description getDescription(PlayerRequirementContext<SimulatorPlayer> context,
                                      RebirthRequirement requirement) {
        SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
        PlayerRebirthStore rebirthStore = simulatorPlayer.getRebirthStore();

        return Description.builder()
                .displayName("Перерождение")
                .info("Перерождение %s из %s".formatted(
                        rebirthStore.getRebirth(), requirement.getValue().getFormatted()))
                .build();
    }

}
