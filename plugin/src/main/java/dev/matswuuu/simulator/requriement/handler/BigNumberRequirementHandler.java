package dev.matswuuu.simulator.requriement.handler;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.context.RequirementContext;
import dev.matswuuu.simulator.requriement.config.BigNumberRequirement;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.util.GenericUtils;

public abstract class BigNumberRequirementHandler<
        C extends RequirementContext,
        R extends BigNumberRequirement> implements RequirementHandler<C, R> {

    @Override
    public boolean supports(RequirementContext context, Requirement requirement) {
        return GenericUtils.matchByGenericSuperClass(getClass(), context, requirement);
    }

    @Override
    public BigNumber getRequired(R requirement) {
        return requirement.getValue();
    }

}
