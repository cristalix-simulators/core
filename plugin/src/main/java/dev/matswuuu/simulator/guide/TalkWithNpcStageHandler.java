package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.requirement.config.world.TalkWithNpcRequirement;
import dev.matswuuu.simulator.requirement.handler.world.TalkWithNpcRequirementHandler;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import org.bukkit.entity.Player;

import java.util.List;

public class TalkWithNpcStageHandler implements GuideStageHandler<SimulatorPlayer> {

    @Override
    public void onStageStarted(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        Player player = simulatorPlayer.getPlayer();
        for (TalkWithNpcRequirement requirement : getRequirements(stage)) {
            FlexibleNPC npc = TalkWithNpcRequirementHandler.getNpc(requirement.getNpcKey());
            npc.addWhoCanView(List.of(player));
        }
    }

    @Override
    public void onStageFinished(SimulatorPlayer simulatorPlayer, GuideStage stage) {
        Player player = simulatorPlayer.getPlayer();
        for (TalkWithNpcRequirement requirement : getRequirements(stage)) {
            FlexibleNPC npc = TalkWithNpcRequirementHandler.getNpc(requirement.getNpcKey());
            npc.removeWhoCanView(List.of(player));
        }
    }

    private List<TalkWithNpcRequirement> getRequirements(GuideStage stage) {
        return stage.getRequirements().stream()
                .map(GuideRequirement::getRequirement)
                .filter(TalkWithNpcRequirement.class::isInstance)
                .map(TalkWithNpcRequirement.class::cast)
                .toList();
    }

}
