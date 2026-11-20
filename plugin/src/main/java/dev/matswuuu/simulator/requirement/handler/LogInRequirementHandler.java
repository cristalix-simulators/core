package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.LogInRequirement;

public class LogInRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, LogInRequirement> {

    @Override
    public BigNumber getRequired(LogInRequirement requirement) {
        return new BigNumber(Math.max(1, requirement.getTimes()));
    }

    @Override
    public RequirementDescription getDescription(RequirementContext context,
                                                 LogInRequirement requirement) {
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_LOG_IN))
                .build();
    }

}
