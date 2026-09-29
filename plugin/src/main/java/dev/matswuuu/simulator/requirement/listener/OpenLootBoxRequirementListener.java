package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.requirement.config.OpenLootBoxRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.RequirementContext;

public class OpenLootBoxRequirementListener
        extends AbstractRequirementListener<RequirementContext> {

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        String lootBoxId = context.getData(OpenLootBoxRequirement.LOOT_BOX_ID);
        return requirement instanceof OpenLootBoxRequirement openLootBoxRequirement
                && openLootBoxRequirement.getLootBoxId().equals(lootBoxId);
    }

    @Override
    protected BigNumber getCount(Context context) {
        return context.getData(OpenLootBoxRequirement.COUNT);
    }

}
