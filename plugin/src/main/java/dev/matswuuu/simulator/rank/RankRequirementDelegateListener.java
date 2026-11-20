package dev.matswuuu.simulator.rank;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.listener.AbstractRequirementListener;

import java.util.Collection;
import java.util.Set;

/**
 * Credits the counter of a rank condition whenever the requirement system credits its
 * requirement.
 */
public class RankRequirementDelegateListener
        implements AbstractRequirementListener.Delegate<RankRequirementContext> {

    private final RankService rankService;

    public RankRequirementDelegateListener(RankService rankService) {
        this.rankService = rankService;
    }

    @Override
    public Collection<Requirement> getRequirements(RankRequirementContext context) {
        Requirement requirement = context.getCondition().getRequirement();
        return requirement == null ? Set.of() : Set.of(requirement);
    }

    @Override
    public void addProgress(RankRequirementContext context, Requirement requirement, BigNumber count) {
        rankService.addProgress(context.getSimulatorPlayer(), context.getCondition(), count);
    }

}
