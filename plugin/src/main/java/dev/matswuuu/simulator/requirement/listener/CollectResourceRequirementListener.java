package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.CollectResourceRequirement;
import dev.matswuuu.simulator.requirement.config.Requirement;

public final class CollectResourceRequirementListener extends AbstractRequirementListener<RequirementContext> {

    public CollectResourceRequirementListener(RequirementService requirementService) {
        super(requirementService);
    }

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        return requirement instanceof CollectResourceRequirement collect
                && collect.getResourceName().equals(context.getData(CollectResourceRequirement.RESOURCE_NAME));
    }

    @Override
    protected BigNumber getCount(Context context) {
        return context.getData(CollectResourceRequirement.AMOUNT);
    }
}
