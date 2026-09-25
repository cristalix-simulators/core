package dev.matswuuu.simulator.requriement.context;

import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.requriement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import lombok.Getter;

@Getter
public class GuideRequirementContext extends PlayerRequirementContext {

    public static final RequirementHandler<GuideRequirementContext, ?> HANDLER = new RequirementHandler<>() {

        @Override
        public BigNumber getRequired(Requirement requirement) {
            throw new UnsupportedOperationException("Must never be called");
        }

        @Override
        public BigNumber getCompleted(GuideRequirementContext context, Requirement requirement) {
            SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
            GuideState guideState = simulatorPlayer.getGuideState();
            return guideState.getProgress(requirement.getId());
        }

    };

    private final GuideStage stage;

    public GuideRequirementContext(SimulatorPlayer player) {
        this(player, null);
    }

    public GuideRequirementContext(SimulatorPlayer player, GuideStage stage) {
        super(player);
        this.stage = stage;
    }

}
