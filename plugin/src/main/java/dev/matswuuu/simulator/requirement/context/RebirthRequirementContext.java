package dev.matswuuu.simulator.requirement.context;

import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;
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
