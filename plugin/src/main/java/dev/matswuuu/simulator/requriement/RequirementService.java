package dev.matswuuu.simulator.requriement;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;

import java.util.HashSet;
import java.util.Set;

public class RequirementService {

    private final Set<RequirementHandler<?, ?>> handlers = new HashSet<>();
    private final Set<RequirementListener<?>> listeners = new HashSet<>();

    public RequirementService() {

    }

    public void registerHandler(RequirementHandler<?, ?> handler) {
        handlers.add(handler);
    }

    public void registerListener(RequirementListener<?> listener) {
        listeners.add(listener);
    }

    @SuppressWarnings("unchecked")
    public <C extends RequirementTarget, R extends Requirement> RequirementHandler<C, R> findHandler(C target, R requirement) {
        return handlers.stream()
                .filter(handler -> handler.supports(target, requirement))
                .findFirst()
                .map(handler -> (RequirementHandler<C, R>) handler)
                .orElseThrow(() -> new IllegalStateException(
                        "No RequirementHandler was found for %s and %s"
                                .formatted(target.getClass(), requirement.getClass())
                ));
    }

    public BigNumber getRequired(RequirementTarget target, Requirement requirement) {
        return findHandler(target, requirement).getRequired(requirement);
    }

    public BigNumber getCompleted(RequirementTarget target, Requirement requirement) {
        return findHandler(target, requirement).getCompleted(target, requirement);
    }

    public double getRequirementProgress(RequirementTarget target, Requirement requirement) {
        return findHandler(target, requirement).getProgress(target, requirement);
    }

    public boolean isRequirementCompleted(RequirementTarget target, Requirement requirement) {
        return findHandler(target, requirement).isCompleted(target, requirement);
    }

    public boolean areRequirementsCompleted(HasRequirements hasRequirements, RequirementTarget target) {
        return hasRequirements.getRequirements().stream()
                .allMatch(requirement -> isRequirementCompleted(target, requirement));
    }

    public Description getDescription(RequirementTarget target, Requirement requirement) {
        return findHandler(target, requirement).getDescription(target, requirement);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public void callListeners(RequirementTarget target,
                              Class<? extends Requirement> targetRequirement,
                              RequirementListener.Context context) {
        for (RequirementListener listener : listeners) {
            if (listener.supports(target)) {
                listener.onCompleted(target, targetRequirement, context);
            }
        }
    }

}
