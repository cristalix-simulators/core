package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.util.GenericUtils;

import java.util.*;

public abstract class AbstractRequirementListener<
        C extends RequirementContext> implements RequirementListener<C> {

    protected final Set<Delegate<?>> delegates = new HashSet<>();

    public AbstractRequirementListener() {

    }

    protected abstract boolean supports(Requirement requirement, Context context);

    protected abstract BigNumber getCount(Context context);

    @SuppressWarnings("unchecked")
    protected <T extends RequirementContext> Optional<Delegate<T>> findDelegate(RequirementContext context) {
        return delegates.stream()
                .filter(delegate -> delegate.supports(context))
                .findFirst()
                .map(delegate -> (Delegate<T>) delegate);
    }

    @Override
    public boolean supports(RequirementContext context) {
        return findDelegate(context).isPresent();
    }

    public void addDelegate(Delegate<? extends C> listener) {
        delegates.add(listener);
    }

    @Override
    public void onCompleted(C context,
                            Class<? extends Requirement> targetRequirement,
                            Context listenerContext) {
        BigNumber count = getCount(listenerContext);
        if (count == null) return;

        Delegate<C> delegate = this.<C>findDelegate(context)
                .orElseThrow();
        delegate.getRequirements(context).stream()
                .filter(targetRequirement::isInstance)
                .filter(requirement -> supports(requirement, listenerContext))
                .forEach(requirement -> delegate.addProgress(context, requirement, count));
    }

    public interface Delegate<C extends RequirementContext> {

        default boolean supports(RequirementContext context) {
            return GenericUtils.matchByGenericInterface(getClass(), context);
        }

        Collection<Requirement> getRequirements(C context);

        void addProgress(C context, Requirement requirement, BigNumber count);

    }

}
