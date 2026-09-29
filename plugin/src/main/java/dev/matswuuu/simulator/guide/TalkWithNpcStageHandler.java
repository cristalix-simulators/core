package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.guide.requirement.TalkWithNpcRequirement;
import dev.matswuuu.simulator.guide.requirement.handler.TalkWithNpcRequirementHandler;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requirement.config.Requirement;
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
                .filter(TalkWithNpcRequirement.class::isInstance)
                .map(TalkWithNpcRequirement.class::cast)
                .toList();
    }

}
