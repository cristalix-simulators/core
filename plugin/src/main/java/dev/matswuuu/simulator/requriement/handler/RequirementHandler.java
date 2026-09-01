package dev.matswuuu.simulator.requriement.handler;

import dev.matswuuu.simulator.requriement.Description;
import dev.matswuuu.simulator.requriement.RequirementContext;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.util.GenericUtils;

public interface RequirementHandler<C extends RequirementContext, R extends Requirement> {

    default boolean supports(RequirementContext context, Requirement requirement) {
        return GenericUtils.matchByGenericInterface(getClass(), context, requirement);
    }

    /**
     * @return 0 - 1
     */
    double getProgress(C context, R requirement);

    default boolean isCompleted(C context, R requirement) {
        return getProgress(context, requirement) >= 1;
    }

    default Description getDescription(C context, R requirement) {
        return Description.builder().build();
    }

}
