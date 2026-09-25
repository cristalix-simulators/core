package dev.matswuuu.simulator.guide.requirement.handler;

import dev.matswuuu.simulator.guide.TargetProvider;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.guide.requirement.InteractEntityRequirement;
import dev.matswuuu.simulator.requriement.context.RequirementContext;
import dev.matswuuu.simulator.requriement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.util.Description;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.world.IWorldObjectManager;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import org.bukkit.Location;

public class InteractEntityRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, InteractEntityRequirement>
        implements TargetProvider<InteractEntityRequirement> {

    @Override
    public BigNumber getRequired(InteractEntityRequirement requirement) {
        return new BigNumber(1);
    }

    @Override
    public Description getDescription(RequirementContext context,
                                      InteractEntityRequirement requirement) {
        return Description.builder()
                .displayName("Поговорите с")
                .info("Поговорите с")
                .build();
    }

    @Override
    public Location getTargetLocation(InteractEntityRequirement requirement) {
        return TalkWithNpcRequirementHandler.getNpc(requirement.getKey()).getLocation();
    }

}
