package dev.matswuuu.simulator.requirement.handler;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.PlayTimeRequirement;

public class PlayTimeRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, PlayTimeRequirement> {

    @Override
    public BigNumber getRequired(PlayTimeRequirement requirement) {
        return requirement.getMinutes();
    }

    @Override
    public RequirementDescription getDescription(RequirementContext context,
                                                 PlayTimeRequirement requirement) {
        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_PLAY_TIME))
                .build();
    }

}
