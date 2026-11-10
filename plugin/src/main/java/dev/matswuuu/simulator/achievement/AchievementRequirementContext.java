package dev.matswuuu.simulator.achievement;

import dev.matswuuu.simulator.achievement.config.AchievementDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import lombok.Getter;

@Getter
public class AchievementRequirementContext extends PlayerRequirementContext {

    public static final RequirementHandler<AchievementRequirementContext, ?> HANDLER = new RequirementHandler<>() {

        @Override
        public BigNumber getRequired(Requirement requirement) {
            throw new UnsupportedOperationException("Must never be called");
        }

        @Override
        public BigNumber getCompleted(AchievementRequirementContext context, Requirement requirement) {
            SimulatorPlayer simulatorPlayer = context.getSimulatorPlayer();
            return simulatorPlayer.getAchievementStore().getProgress(context.getDefinition().getKey());
        }

    };

    private final AchievementDefinition definition;

    public AchievementRequirementContext(SimulatorPlayer player, AchievementDefinition definition) {
        super(player);
        this.definition = definition;
    }

}
