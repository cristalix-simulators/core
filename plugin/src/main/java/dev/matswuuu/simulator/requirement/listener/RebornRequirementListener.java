package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.config.rebirth.RebornRequirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;

/**
 * Credits {@link RebornRequirement} progress on every successful rebirth. The requirement has no
 * discriminator, so every reborn requirement of the enclosing context advances by one.
 */
public class RebornRequirementListener
        extends AbstractRequirementListener<RequirementContext> {

    public RebornRequirementListener(RequirementService requirementService) {
        super(requirementService);
    }

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        return requirement instanceof RebornRequirement;
    }

    @Override
    protected BigNumber getCount(Context context) {
        return new BigNumber(1);
    }

}
