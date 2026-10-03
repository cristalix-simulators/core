package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.JoinEventRequirement;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;

/**
 * Credits {@link JoinEventRequirement} progress on every event registration. A requirement with a
 * null event id accepts any event; otherwise only the pinned event counts. Each participation is
 * worth one, so the requirement's own {@code times} is the target rather than the increment.
 */
public class JoinEventRequirementListener
        extends AbstractRequirementListener<RequirementContext> {

    public JoinEventRequirementListener(RequirementService requirementService) {
        super(requirementService);
    }

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        String eventId = context.getData(JoinEventRequirement.EVENT_ID);
        return requirement instanceof JoinEventRequirement joinEventRequirement
                && (joinEventRequirement.getEventId() == null
                || joinEventRequirement.getEventId().equals(eventId));
    }

    @Override
    protected BigNumber getCount(Context context) {
        return new BigNumber(1);
    }

}
