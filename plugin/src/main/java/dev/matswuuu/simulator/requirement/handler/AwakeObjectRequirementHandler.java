package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.AwakeObjectRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;

public class AwakeObjectRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, AwakeObjectRequirement> {

    @Override
    public BigNumber getRequired(AwakeObjectRequirement requirement) {
        return requirement.getCount();
    }

    @Override
    public RequirementDescription getDescription(RequirementContext context,
                                                 AwakeObjectRequirement requirement) {
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_AWAKE_OBJECT))
                .build();
    }

}
