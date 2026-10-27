package dev.matswuuu.simulator.requirement.listener;

import dev.matswuuu.simulator.requirement.config.AwakeObjectRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementService;

import java.util.Objects;

public class GuideAwakeRequirementListener extends AbstractRequirementListener<RequirementContext> {

    public GuideAwakeRequirementListener(RequirementService requirementService) {
        super(requirementService);
    }

    @Override
    protected boolean supports(Requirement requirement, Context context) {
        String objectType = context.getData(AwakeObjectRequirement.OBJECT_TYPE);
        boolean success = Boolean.TRUE.equals(context.getData(AwakeObjectRequirement.SUCCESS));
        return requirement instanceof AwakeObjectRequirement awakeObjectRequirement
                && Objects.equals(awakeObjectRequirement.getObjectType(), objectType)
                && (success || awakeObjectRequirement.isCountFailures());
    }

    @Override
    protected BigNumber getCount(Context context) {
        return context.getData(AwakeObjectRequirement.AWAKE_COUNT);
    }

}
