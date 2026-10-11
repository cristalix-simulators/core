package dev.matswuuu.simulator.requirement.handler;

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
                    .displayName("Поучаствуйте в событии §a«%s»§r".formatted(requirement.getEventId()))
                    .build();
        }

        int times = requirement.getTimes();
        return RequirementDescription.builder()
                .displayName("Поучаствуйте в %s".formatted(
                        Humanizer.plural(times, "любом событии", "любых событиях", "любых событиях")
                ))
                .build();
    }

}
