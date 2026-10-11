package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.requirement.config.OpenLootBoxRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;

public class OpenLootBoxRequirementListener
        extends AbstractRequirementListener<RequirementContext> {

    public OpenLootBoxRequirementListener(RequirementService requirementService) {
        super(requirementService);
    }

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        String openedLootBoxId = context.getData(OpenLootBoxRequirement.OPENED_LOOT_BOX_ID);
        return requirement instanceof OpenLootBoxRequirement openLootBoxRequirement
                && openLootBoxRequirement.matchesLootBox(openedLootBoxId);
    }

    @Override
    protected BigNumber getCount(Context context) {
        return context.getData(OpenLootBoxRequirement.COUNT);
    }

}
