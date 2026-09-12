package dev.matswuuu.simulator.requriement.handler;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.RequirementTarget;
import dev.matswuuu.simulator.util.Description;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.util.GenericUtils;

public interface RequirementHandler<C extends RequirementTarget, R extends Requirement> {

    default boolean supports(RequirementTarget target, Requirement requirement) {
        return GenericUtils.matchByGenericInterface(getClass(), target, requirement);
    }

    BigNumber getRequired(R requirement);

    BigNumber getCompleted(C target, R requirement);

    /**
     * @return 0 - 1
     */
    default double getProgress(C target, R requirement) {
        BigNumber required = getRequired(requirement);
        BigNumber completed = getCompleted(target, requirement);
        return completed.copy().divide(required).toDouble();
    }

    default boolean isCompleted(C target, R requirement) {
        return getProgress(target, requirement) >= 1;
    }

    default Description getDescription(C target, R requirement) {
        return Description.builder().build();
    }

}
