package dev.matswuuu.simulator.requirement.context;

import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.world.SimulatorWorld;
import lombok.Getter;

@Getter
public class WorldRequirementContext extends PlayerRequirementContext {

    private final SimulatorWorld world;

    public WorldRequirementContext(SimulatorPlayer player) {
        this(player, null);
    }

    public WorldRequirementContext(SimulatorPlayer player, SimulatorWorld world) {
        super(player);
        this.world = world;
    }

}
