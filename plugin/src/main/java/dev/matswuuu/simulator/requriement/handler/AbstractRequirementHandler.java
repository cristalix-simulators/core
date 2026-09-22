package dev.matswuuu.simulator.requriement.handler;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.requriement.context.RequirementContext;
import dev.matswuuu.simulator.util.GenericUtils;

import java.util.HashSet;
import java.util.Set;

public abstract class AbstractRequirementHandler<
        C extends RequirementContext,
        R extends Requirement> implements RequirementHandler<C, R> {

    private final Set<RequirementHandler<C, R>> delegates = new HashSet<>();

    public void addDelegate(RequirementHandler<C, R> resolver) {
        delegates.add(resolver);
    }

    @Override
    public BigNumber getCompleted(C context, R requirement) {
        return delegates.stream()
                .filter(resolver -> resolver.supports(context, requirement))
                .findFirst()
                .map(resolver -> resolver.getCompleted(context, requirement))
                .orElseThrow();
    }

}
