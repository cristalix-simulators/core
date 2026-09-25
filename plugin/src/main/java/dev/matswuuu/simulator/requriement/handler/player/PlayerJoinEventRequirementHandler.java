package dev.matswuuu.simulator.requriement.handler.player;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.config.JoinEventRequirement;
import dev.matswuuu.simulator.requriement.context.RequirementContext;
import dev.matswuuu.simulator.requriement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class PlayerJoinEventRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, JoinEventRequirement> {

    @Override
    public BigNumber getRequired(JoinEventRequirement requirement) {
        return new BigNumber(Math.max(1, requirement.getTimes()));
    }

    @Override
    public Description getDescription(RequirementContext context,
                                      JoinEventRequirement requirement) {
        int times = Math.max(1, requirement.getTimes());
        BigNumber completed = getCompleted(context, requirement);
        if (requirement.getEventId() != null) {
            return Description.builder()
                    .displayName("Участвуйте в событии «%s» %s раз".formatted(
                            requirement.getEventId(), times))
                    .info("Участий %s из %s".formatted(completed.getFormatted(), times))
                    .build();
        }
        return Description.builder()
                .displayName("Участвуйте в событиях %s раз".formatted(times))
                .info("Участий %s из %s".formatted(completed.getFormatted(), times))
                .build();
    }

}
