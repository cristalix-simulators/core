package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.config.UseItemRequirement;

public class UseItemRequirementListener
        extends AbstractRequirementListener<RequirementContext> {

    public UseItemRequirementListener(RequirementService requirementService) {
        super(requirementService);
    }

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        String itemName = context.getData(UseItemRequirement.ITEM_NAME);
        return requirement instanceof UseItemRequirement useItemRequirement
                && useItemRequirement.matches(itemName);
    }

    @Override
    protected BigNumber getCount(Context context) {
        return context.getData(UseItemRequirement.QUANTITY);
    }

}
