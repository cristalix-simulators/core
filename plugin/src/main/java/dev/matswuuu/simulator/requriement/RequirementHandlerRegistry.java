package dev.matswuuu.simulator.requriement;

import dev.matswuuu.simulator.requriement.config.Requirement;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;

import java.util.HashSet;
import java.util.Set;

public class RequirementHandlerRegistry {

    private final Set<RequirementHandler<?, ?>> handlers = new HashSet<>();

    public RequirementHandlerRegistry() {

    }

    public void registerHandler(RequirementHandler<?, ?> handler) {
        handlers.add(handler);
    }

    @SuppressWarnings("unchecked")
    public <C extends RequirementContext, R extends Requirement> RequirementHandler<C, R> findHandler(C context, R requirement) {
        return handlers.stream()
                .filter(handler -> handler.supports(context, requirement))
                .findFirst()
                .map(handler -> (RequirementHandler<C, R>) handler)
                .orElseThrow(() -> new IllegalStateException(
                        "No RequirementHandler was found for %s and %s"
                                .formatted(context.getClass(), requirement.getClass())
                ));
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

    public Description getDescription(RequirementContext context, Requirement requirement) {
        return findHandler(context, requirement).getDescription(context, requirement);
    }

}
