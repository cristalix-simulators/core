package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.util.GenericUtils;

import java.util.*;

public abstract class AbstractRequirementListener<
        C extends RequirementContext> implements RequirementListener<C> {

    protected final Set<Delegate<?>> delegates = new HashSet<>();

    /**
     * Resolves the handler that answers how far a requirement has got. Held here because the credit
     * below brackets itself around that answer, and the listener is the only place holding both the
     * requirement instance and the delegate that writes its progress.
     */
    protected final RequirementService requirementService;

    protected AbstractRequirementListener(RequirementService requirementService) {
        this.requirementService = requirementService;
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
                .forEach(requirement -> credit(delegate, context, requirement, count));
    }

    /**
     * Credits one requirement and brackets the credit with the requirement's completion state.
     *
     * <p>The bracket has to be taken here rather than in {@code RequirementService#callListeners},
     * which only ever receives the requirement <em>type</em>: the concrete instances live in
     * {@link Delegate#getRequirements}, and the same delegate is what applies the credit. Reading
     * before as well as after is what distinguishes a requirement that just became complete from one
     * that already was and is being credited again — without the "before" read a requirement past
     * its target would re-announce itself on every later credit.
     *
     * <p>Both reads go through {@link RequirementService#isRequirementCompleted}, so a pair no
     * handler resolves throws here rather than crediting silently.
     */
    private void credit(Delegate<C> delegate,
                        C context,
                        Requirement requirement,
                        BigNumber count) {
        boolean completedBefore = requirementService.isRequirementCompleted(context, requirement);
        delegate.addProgress(context, requirement, count);
        boolean completedAfter = requirementService.isRequirementCompleted(context, requirement);

        if (completedBefore || !completedAfter) {
            return;
        }

        requirementService.callCompletedListeners(context, requirement);
    }

    public interface Delegate<C extends RequirementContext> {

        default boolean supports(RequirementContext context) {
            return GenericUtils.matchByGenericInterface(getClass(), context);
        }

        Collection<Requirement> getRequirements(C context);

        void addProgress(C context, Requirement requirement, BigNumber count);

    }

}
