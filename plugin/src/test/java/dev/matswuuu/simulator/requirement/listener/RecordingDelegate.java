package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.guide.GuideRequirementContext;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Records the progress an {@link AbstractRequirementListener} would credit, so listener
 * filtering can be asserted without a Bukkit server. Names {@link GuideRequirementContext}
 * directly because {@code Delegate.supports()} resolves the context type through the FIRST
 * parameterized interface of the runtime class; a shared generic base would erase down to a
 * type variable and break {@code GenericUtils.getTypeArguments}.
 */
public class RecordingDelegate implements AbstractRequirementListener.Delegate<GuideRequirementContext> {

    public record ProgressCall(GuideRequirementContext context, Requirement requirement, BigNumber count) {
    }

    private final Collection<Requirement> requirements;
    private final List<ProgressCall> calls = new ArrayList<>();

    public RecordingDelegate(Collection<Requirement> requirements) {
        this.requirements = requirements;
    }

    public List<ProgressCall> calls() {
        return calls;
    }

    public List<String> progressIds() {
        return calls.stream()
                .map(call -> call.requirement().getId())
                .toList();
    }

    @Override
    public Collection<Requirement> getRequirements(GuideRequirementContext context) {
        return requirements;
    }

    @Override
    public void addProgress(GuideRequirementContext context, Requirement requirement, BigNumber count) {
        calls.add(new ProgressCall(context, requirement, count));
    }

}
