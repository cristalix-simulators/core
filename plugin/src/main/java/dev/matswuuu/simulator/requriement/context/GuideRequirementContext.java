package dev.matswuuu.simulator.requriement.context;

import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import lombok.Getter;

@Getter
public class GuideRequirementContext extends PlayerRequirementContext {

    private final GuideStage stage;

    public GuideRequirementContext(SimulatorPlayer player) {
        this(player, null);
    }

    public GuideRequirementContext(SimulatorPlayer player, GuideStage stage) {
        super(player);
        this.stage = stage;
    }

}
