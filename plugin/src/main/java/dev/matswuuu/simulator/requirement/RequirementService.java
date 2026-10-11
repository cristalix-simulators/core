package dev.matswuuu.simulator.requirement;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class RequirementService {

    private final Set<RequirementHandler<?, ?>> handlers = new HashSet<>();
    private final Set<RequirementListener<?>> listeners = new HashSet<>();
    private final Set<RequirementCompletedListener<?>> completedListeners = new HashSet<>();
    private final Set<Function<SimulatorPlayer, Collection<RequirementContext>>> contextProviders = new HashSet<>();

    private final Map<HandlerKey, RequirementHandler<?, ?>> handlerCache = new HashMap<>();

    public RequirementService() {

    }

    public void registerHandler(RequirementHandler<?, ?> handler) {
        handlers.add(handler);
        // Cleared wholesale rather than per-key. A new handler does not only fill gaps: because
        // `handlers` is a HashSet, "the first match" is not stable across mutations, so a late
        // registration can also steal a key that already resolved to something else. Clearing is
        // O(1) against a cache that holds at most (context types x requirement types) entries.
        handlerCache.clear();
    }

    public void registerListener(RequirementListener<?> listener) {
        listeners.add(listener);
    }

    /**
     * Registers a consumer of the moment a requirement crosses to complete.
     *
     * <p>Separate from {@link #registerListener} because the two fire on opposite edges of the same
     * credit: a requirement listener <em>causes</em> progress by crediting a requirement, and a
     * completed listener <em>observes</em> the credit that finished one. Registering a consumer
     * through {@link #registerListener} would have it fire on every credit instead of only the one
     * that completed the requirement.
     */
    public void registerCompletedListener(RequirementCompletedListener<?> listener) {
        completedListeners.add(listener);
    }

    @SuppressWarnings("unchecked")
    public <C extends RequirementContext, R extends Requirement> RequirementHandler<C, R> findHandler(C context, R requirement) {
        // A null argument is not part of the key: `GenericUtils.match` skips nulls, so a null
        // context or requirement matches by default, and `context.getClass()` would NPE where the
        // uncached stream did not. Such a lookup falls through uncached rather than changing shape.
        HandlerKey key = context == null || requirement == null
                ? null
                : new HandlerKey(context.getClass(), requirement.getClass());

        if (key != null) {
            RequirementHandler<?, ?> cached = handlerCache.get(key);
            if (cached != null) {
                return (RequirementHandler<C, R>) cached;
            }
        }

        return handlers.stream()
                .filter(handler -> handler.supports(context, requirement))
                .findFirst()
                .map(handler -> {
                    // Only a hit is remembered. A miss throws, and caching it as absent would make
                    // the throw permanent for that key even after the missing handler is registered.
                    if (key != null) {
                        handlerCache.put(key, handler);
                    }
                    return (RequirementHandler<C, R>) handler;
                })
                .orElseThrow(() -> new IllegalStateException(
                        "No RequirementHandler was found for %s and %s. Either the requirement type has no "
                                // The classes are read inside the message builder, so a null argument would
                                // trade the IllegalStateException this reports for a NullPointerException
                                // thrown from the failure path itself.
                                .formatted(context == null ? "null" : context.getClass(),
                                        requirement == null ? "null" : requirement.getClass())
                                + "handler, or the handler was registered without a delegate for this context."
                                + " Progress-backed handlers are delegated per context; state-derived ones "
                                + "(resource, rebirth) declare the context type themselves."
                ));
    }

    public void addContextsProvider(Function<SimulatorPlayer, Collection<RequirementContext>> provider) {
        contextProviders.add(provider);
    }

    public void addContextProvider(Function<SimulatorPlayer, RequirementContext> provider) {
        contextProviders.add(simulatorPlayer -> Set.of(provider.apply(simulatorPlayer)));
    }

    public Set<RequirementContext> getContexts(SimulatorPlayer simulatorPlayer) {
        return contextProviders.stream()
                .flatMap(provider -> provider.apply(simulatorPlayer).stream())
                .collect(Collectors.toSet());
    }

    public BigNumber getRequired(RequirementContext context, Requirement requirement) {
        return findHandler(context, requirement).getRequired(requirement);
    }

    public BigNumber getCompleted(RequirementContext context, Requirement requirement) {
        return findHandler(context, requirement).getCompleted(context, requirement);
    }

    public double getRequirementProgress(RequirementContext context, Requirement requirement) {
        return findHandler(context, requirement).getProgress(context, requirement);
    }

    public boolean isRequirementCompleted(RequirementContext context, Requirement requirement) {
        return findHandler(context, requirement).isCompleted(context, requirement);
    }

    public boolean areRequirementsCompleted(HasRequirements hasRequirements, RequirementContext context) {
        return hasRequirements.getRequirements().stream()
                .allMatch(requirement -> isRequirementCompleted(context, requirement));
    }

    public RequirementDescription getDescription(RequirementContext context, Requirement requirement) {
        return findHandler(context, requirement).getDescription(context, requirement);
    }

    public RequirementData getRequirementData(RequirementContext context,
                                              Requirement requirement) {
        RequirementData data = new RequirementData();
        data.setDescription(getDescription(context, requirement));
        data.setRequired(getRequired(context, requirement));
        data.setCompleted(getCompleted(context, requirement));
        data.setProgress(getRequirementProgress(context, requirement));
        return data;
    }

    public List<RequirementData> getRequirementsData(RequirementContext context,
                                                     Collection<Requirement> requirements) {
        return requirements.stream()
                .map(requirement -> getRequirementData(context, requirement))
                .toList();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public void callListeners(RequirementContext context,
                              Class<? extends Requirement> targetRequirement,
                              RequirementListener.Context listenerContext) {
        for (RequirementListener listener : listeners) {
            if (listener.supports(context)) {
                listener.onCompleted(context, targetRequirement, listenerContext);
            }
        }
    }

    public void callListeners(SimulatorPlayer simulatorPlayer,
                              Class<? extends Requirement> targetRequirement,
                              RequirementListener.Context listenerContext) {
        for (RequirementContext context : getContexts(simulatorPlayer)) {
            callListeners(context, targetRequirement, listenerContext);
        }
    }

    /**
     * Notifies every completed listener that supports {@code context} that {@code requirement} has
     * just become complete.
     *
     * <p>Unlike {@link #callListeners} this takes the context rather than fanning out over a
     * player's: the crossing is observed against the one context whose progress was written, so
     * there is nothing to fan out to. The caller is
     * {@code AbstractRequirementListener#credit}, which has already bracketed the credit and knows
     * the requirement was incomplete beforehand.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void callCompletedListeners(RequirementContext context, Requirement requirement) {
        for (RequirementCompletedListener listener : completedListeners) {
            if (listener.supports(context)) {
                listener.onRequirementCompleted(context, requirement);
            }
        }
    }

    /**
     * Identity of the two runtime types {@link #findHandler} dispatches on.
     *
     * <p>The key is sound because every {@code supports} implementation is a pure function of it, given a
     * fixed set of handlers:
     *
     * <ul>
     *   <li>{@link RequirementHandler#supports} resolves through
     *       {@code GenericUtils.matchByGenericInterface(getClass(), context, requirement)}, which reads
     *       {@code getClass().getGenericInterfaces()} — immutable for the life of a {@code Class} — and
     *       tests the two arguments with {@code isAssignableFrom}, i.e. purely on their classes.
     *   <li>{@link dev.matswuuu.simulator.requirement.handler.AbstractRequirementHandler#supports} adds
     *       one more condition: a matching <em>delegate</em> must exist. That is the part worth thinking
     *       about, because a delegate could in principle be added late and flip the answer. It does not
     *       happen: {@code addDelegate} is called only from instance initialisers and from the statement
     *       immediately following a handler's {@code new}, all during {@code SimulatorModule}'s wiring,
     *       and {@code handlers} itself is only mutated through {@link #registerHandler}, which clears this
     *       cache. So for a fixed handler set the delegate graph is fixed too, and the pair of classes
     *       still determines the answer.
     *   <li>A handler whose answer depended on anything other than those two classes would break the
     *       cache. There are none, and any such handler must route the variable part through the
     *       requirement's own data — which {@code findHandler} never inspects.
     * </ul>
     */
    private record HandlerKey(Class<?> contextClass, Class<?> requirementClass) {

    }

}
