package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.util.GenericUtils;

public interface RequirementHandler<C extends RequirementContext, R extends Requirement> {

    default boolean supports(RequirementContext context, Requirement requirement) {
        return GenericUtils.matchByGenericInterface(getClass(), context, requirement);
    }

    BigNumber getRequired(R requirement);

    BigNumber getCompleted(C context, R requirement);

    /**
     * @return 0 - 1
     */
    default double getProgress(C context, R requirement) {
        BigNumber required = getRequired(requirement);
        BigNumber completed = getCompleted(context, requirement);
        return completed.copy().divide(required).toDouble();
    }

    default boolean isCompleted(C context, R requirement) {
        return getProgress(context, requirement) >= 1;
    }

    default RequirementDescription getDescription(C context, R requirement) {
        return RequirementDescription.builder().build();
    }

}
