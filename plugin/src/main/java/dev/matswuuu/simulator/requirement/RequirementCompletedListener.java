package dev.matswuuu.simulator.requirement;

import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.util.GenericUtils;

public interface RequirementCompletedListener<C extends RequirementContext> {

    default boolean supports(RequirementContext context) {
        return GenericUtils.matchByGenericInterface(getClass(), context);
    }

    void onRequirementCompleted(C context, Requirement requirement);

}
