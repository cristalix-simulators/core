package dev.matswuuu.simulator.requriement.handler;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.RequirementTarget;
import dev.matswuuu.simulator.requriement.config.BigNumberRequirement;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.util.GenericUtils;

public abstract class BigNumberRequirementHandler<
        C extends RequirementTarget,
        R extends BigNumberRequirement> implements RequirementHandler<C, R> {

    @Override
    public boolean supports(RequirementTarget target, Requirement requirement) {
        return GenericUtils.matchByGenericSuperClass(getClass(), target, requirement);
    }

    @Override
    public BigNumber getRequired(R requirement) {
        return requirement.getValue();
    }

}
