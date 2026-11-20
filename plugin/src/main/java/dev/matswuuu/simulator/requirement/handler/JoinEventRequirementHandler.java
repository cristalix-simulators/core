package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.JoinEventRequirement;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.util.Humanizer;

public class JoinEventRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, JoinEventRequirement> {

    @Override
    public BigNumber getRequired(JoinEventRequirement requirement) {
        return new BigNumber(Math.max(1, requirement.getTimes()));
    }

    @Override
    public RequirementDescription getDescription(RequirementContext context,
                                                 JoinEventRequirement requirement) {
        if (requirement.getEventId() != null) {
            return RequirementDescription.builder()
                    .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_JOIN_EVENT, requirement.getEventId()))
                    .build();
        }

        int times = requirement.getTimes();
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_JOIN_EVENT_ANY,
                        SimulatorI18n.of(Humanizer.plural(
                                times,
                                SimulatorI18n.REQUIREMENT_ANY_EVENT_ONE,
                                SimulatorI18n.REQUIREMENT_ANY_EVENT_FEW,
                                SimulatorI18n.REQUIREMENT_ANY_EVENT_MANY
                        ))
                ))
                .build();
    }

}
