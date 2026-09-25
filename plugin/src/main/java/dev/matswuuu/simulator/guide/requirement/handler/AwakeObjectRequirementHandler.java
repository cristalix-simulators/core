package dev.matswuuu.simulator.guide.requirement.handler;

import dev.matswuuu.simulator.guide.requirement.AwakeObjectRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.context.RequirementContext;
import dev.matswuuu.simulator.requriement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.util.Description;

public class AwakeObjectRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, AwakeObjectRequirement> {

    @Override
    public BigNumber getRequired(AwakeObjectRequirement requirement) {
        return requirement.getCount();
    }

    @Override
    public Description getDescription(RequirementContext context,
                                      AwakeObjectRequirement requirement) {
        return Description.builder()
                .displayName("Пробудите питомца")
                .info("Пробудите питомца")
                .build();
    }

}
