package dev.matswuuu.simulator.requriement.handler;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.requriement.context.RequirementContext;
import dev.matswuuu.simulator.util.GenericUtils;

import java.lang.reflect.Type;
import java.util.HashSet;
import java.util.Set;

public abstract class AbstractRequirementHandler<
        C extends RequirementContext,
        R extends Requirement> implements RequirementHandler<C, R> {

    private final Set<RequirementHandler<?, ?>> delegates = new HashSet<>();

    @Override
    public boolean supports(RequirementContext context, Requirement requirement) {
        Type requirementType = GenericUtils.getAnyTypeArguments(getClass())[1];
        boolean typeMatches = requirementType instanceof Class<?> type
                ? type.isInstance(requirement)
                : requirementType.equals(requirement.getClass());
        return typeMatches
                && delegates.stream().anyMatch(delegate -> delegate.supports(context, requirement));
    }

    public void addDelegate(RequirementHandler<?, ?> resolver) {
        delegates.add(resolver);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public BigNumber getCompleted(C context, R requirement) {
        return delegates.stream()
                .filter(resolver -> resolver.supports(context, requirement))
                .findFirst()
                .map(resolver -> ((RequirementHandler) resolver).getCompleted(context, requirement))
                .orElseThrow();
    }

}
