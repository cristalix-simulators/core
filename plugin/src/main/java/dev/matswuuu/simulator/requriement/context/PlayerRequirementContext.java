package dev.matswuuu.simulator.requriement.context;

import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class PlayerRequirementContext implements RequirementContext {

    private final SimulatorPlayer simulatorPlayer;

}
