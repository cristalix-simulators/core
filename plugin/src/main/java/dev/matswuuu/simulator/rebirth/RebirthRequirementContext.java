package dev.matswuuu.simulator.rebirth;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import lombok.Getter;

@Getter
public class RebirthRequirementContext extends PlayerRequirementContext {

    private final RebirthLevelProperties level;

    public RebirthRequirementContext(SimulatorPlayer player) {
        this(player, null);
    }

    public RebirthRequirementContext(SimulatorPlayer player, RebirthLevelProperties level) {
        super(player);
        this.level = level;
    }

}
