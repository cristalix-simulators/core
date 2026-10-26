package dev.matswuuu.simulator.guide;

import dev.matswuuu.simulator.guide.config.GuideRequirement;
import dev.matswuuu.simulator.guide.config.GuideStage;
import dev.matswuuu.simulator.requirement.config.world.TalkWithNpcRequirement;
import dev.matswuuu.simulator.requirement.handler.world.TalkWithNpcRequirementHandler;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;

import java.util.List;

/**
 * Shows the npc of a {@link TalkWithNpcRequirement} to the player while it is the current guide requirement.
 */
public class TalkWithNpcStageHandler implements GuideStageHandler<SimulatorPlayer> {

    @Override
    public void onRequirementStarted(SimulatorPlayer simulatorPlayer, GuideStage stage, GuideRequirement requirement) {
        if (requirement.getRequirement() instanceof TalkWithNpcRequirement talkWithNpcRequirement) {
            FlexibleNPC npc = TalkWithNpcRequirementHandler.getNpc(talkWithNpcRequirement.getNpcKey());
            npc.addWhoCanView(List.of(simulatorPlayer.getPlayer()));
        }
    }

    @Override
    public void onRequirementFinished(SimulatorPlayer simulatorPlayer, GuideStage stage, GuideRequirement requirement) {
        if (requirement.getRequirement() instanceof TalkWithNpcRequirement talkWithNpcRequirement) {
            FlexibleNPC npc = TalkWithNpcRequirementHandler.getNpc(talkWithNpcRequirement.getNpcKey());
            npc.removeWhoCanView(List.of(simulatorPlayer.getPlayer()));
        }
    }

}
