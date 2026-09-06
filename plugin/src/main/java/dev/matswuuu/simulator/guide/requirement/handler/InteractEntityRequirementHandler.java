package dev.matswuuu.simulator.guide.requirement.handler;

import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.TargetProvider;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.guide.requirement.InteractEntityRequirement;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.world.IWorldObjectManager;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import org.bukkit.Location;

public class InteractEntityRequirementHandler implements
        RequirementHandler<SimulatorPlayer, InteractEntityRequirement>,
        TargetProvider<InteractEntityRequirement> {

    private FlexibleNPC getNpc(String key) {
        IWorldObjectManager worldObjectManager = Wada.get().getWorldObjectManager();
        FlexibleNPC npc = (FlexibleNPC) worldObjectManager.findObjectByKey(key);
        if (npc == null) {
            throw new IllegalStateException("No npc found for key: %s".formatted(key));
        }
        return npc;
    }

    @Override
    public BigNumber getRequired(InteractEntityRequirement requirement) {
        return new BigNumber(1);
    }

    @Override
    public BigNumber getCompleted(SimulatorPlayer target,
                                  InteractEntityRequirement requirement) {
        GuideState guideState = target.getGuideState();
        return guideState.getProgress(requirement.getKey());
    }

    @Override
    public Description getDescription(SimulatorPlayer target,
                                      InteractEntityRequirement requirement) {
        return Description.builder()
                .displayName("Поговорите с")
                .info("Поговорите с")
                .build();
    }

    @Override
    public Location getTargetLocation(InteractEntityRequirement requirement) {
        return getNpc(requirement.getKey()).getLocation();
    }

}
