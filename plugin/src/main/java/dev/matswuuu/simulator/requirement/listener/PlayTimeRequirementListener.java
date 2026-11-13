package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.PlayTimeRequirement;
import dev.matswuuu.simulator.requirement.config.Requirement;

/**
 * Credits {@link PlayTimeRequirement} progress with the minutes the player has played.
 */
public class PlayTimeRequirementListener
        extends AbstractRequirementListener<RequirementContext> {

    public PlayTimeRequirementListener(RequirementService requirementService) {
        super(requirementService);
    }

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        return requirement instanceof PlayTimeRequirement;
    }

    @Override
    protected BigNumber getCount(Context context) {
        return context.getData(PlayTimeRequirement.MINUTES);
    }

}
