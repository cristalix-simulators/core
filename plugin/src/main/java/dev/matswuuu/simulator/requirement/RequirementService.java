package dev.matswuuu.simulator.requirement;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.handler.RequirementHandler;
import dev.matswuuu.simulator.requirement.listener.RequirementListener;
import dev.matswuuu.simulator.reward.RewardDescription;
import dev.matswuuu.simulator.util.Description;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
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
    public <C extends RequirementContext, R extends Requirement> RequirementHandler<C, R> findHandler(C context, R requirement) {
        return handlers.stream()
                .filter(handler -> handler.supports(context, requirement))
                .findFirst()
                .map(handler -> (RequirementHandler<C, R>) handler)
                .orElseThrow(() -> new IllegalStateException(
                        "No RequirementHandler was found for %s and %s. Either the requirement type has no "
                                .formatted(context.getClass(), requirement.getClass())
                                + "handler, or the handler was registered without a delegate for this context."
                                + " Progress-backed handlers are delegated per context; state-derived ones "
                                + "(resource, rebirth) declare the context type themselves."
                ));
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

}
