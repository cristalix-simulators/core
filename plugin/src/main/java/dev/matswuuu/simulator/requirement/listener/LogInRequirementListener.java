package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;
import dev.matswuuu.simulator.requirement.config.LogInRequirement;
import dev.matswuuu.simulator.requirement.config.Requirement;

/**
 * Credits {@link LogInRequirement} progress by one on every log in.
 */
public class LogInRequirementListener
        extends AbstractRequirementListener<RequirementContext> {

    public LogInRequirementListener(RequirementService requirementService) {
        super(requirementService);
    }

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        return requirement instanceof LogInRequirement;
    }

    @Override
    protected BigNumber getCount(Context context) {
        return new BigNumber(1);
    }

}
