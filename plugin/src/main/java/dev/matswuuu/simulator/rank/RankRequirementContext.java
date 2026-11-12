package dev.matswuuu.simulator.rank;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rank.config.RankCondition;
import dev.matswuuu.simulator.requirement.PlayerRequirementContext;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import lombok.Getter;

/**
 * The requirement of one rank condition, as the player progresses it.
 *
 * <p>The progress is the counter of the condition, so the requirement system and the rank menu
 * read the same number.
 */
@Getter
public class RankRequirementContext extends PlayerRequirementContext {

    public static final RequirementHandler<RankRequirementContext, ?> HANDLER = new RequirementHandler<>() {

        @Override
        public BigNumber getRequired(Requirement requirement) {
            throw new UnsupportedOperationException("Must never be called");
        }

        @Override
        public BigNumber getCompleted(RankRequirementContext context, Requirement requirement) {
            return context.getSimulatorPlayer().getStatistic(RankService.statisticKeyOf(context.getCondition()));
        }

    };

    private final RankCondition condition;

    public RankRequirementContext(SimulatorPlayer player, RankCondition condition) {
        super(player);
        this.condition = condition;
    }

}
