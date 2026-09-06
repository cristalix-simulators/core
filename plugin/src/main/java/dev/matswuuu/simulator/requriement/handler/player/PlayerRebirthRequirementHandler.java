package dev.matswuuu.simulator.requriement.handler.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.PlayerRebirthStore;
import dev.matswuuu.simulator.util.Description;
import dev.matswuuu.simulator.requriement.config.RebirthRequirement;
import dev.matswuuu.simulator.requriement.handler.BigNumberRequirementHandler;

public class PlayerRebirthRequirementHandler
        extends BigNumberRequirementHandler<SimulatorPlayer, RebirthRequirement> {

    @Override
    public BigNumber getCompleted(SimulatorPlayer target,
                                  RebirthRequirement requirement) {
        PlayerRebirthStore rebirthStore = target.getRebirthStore();
        return new BigNumber(rebirthStore.getRebirth());
    }

    @Override
    public Description getDescription(SimulatorPlayer target,
                                      RebirthRequirement requirement) {
        PlayerRebirthStore rebirthStore = target.getRebirthStore();
        return Description.builder()
                .displayName("Перерождение")
                .info("Перерождение %s из %s".formatted(
                        rebirthStore.getRebirth(), requirement.getValue().getFormatted()))
                .build();
    }

}
