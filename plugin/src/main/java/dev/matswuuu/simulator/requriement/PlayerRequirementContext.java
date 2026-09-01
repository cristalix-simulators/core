package dev.matswuuu.simulator.requriement;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class PlayerRequirementContext<T extends SimulatorPlayer> extends RequirementContext {

    private final T simulatorPlayer;

    public PlayerRequirementContext(T simulatorPlayer) {
        this.simulatorPlayer = simulatorPlayer;
    }

}
