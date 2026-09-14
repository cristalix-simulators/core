package dev.matswuuu.simulator.guide.requirement.handler;

import dev.matswuuu.config.wada.vanilladialog.VanillaDialogProperties;
import dev.matswuuu.simulator.guide.GuideState;
import dev.matswuuu.simulator.guide.TargetProvider;
import dev.matswuuu.simulator.guide.requirement.TalkWithNpcRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.requriement.context.GuideRequirementContext;
import dev.matswuuu.simulator.requriement.handler.RequirementHandler;
import dev.matswuuu.simulator.util.Description;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.common.world.IWorldObjectManager;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.common.NpcData;
import org.bukkit.Location;

public class TalkWithNpcRequirementHandler implements
        RequirementHandler<GuideRequirementContext, TalkWithNpcRequirement>,
        TargetProvider<TalkWithNpcRequirement> {

    public static FlexibleNPC getNpc(String key) {
        IWorldObjectManager worldObjectManager = Wada.get().getWorldObjectManager();
        FlexibleNPC npc = (FlexibleNPC) worldObjectManager.findObjectByKey(key);
        if (npc == null) {
            throw new IllegalStateException("No npc found for key: %s".formatted(key));
        }
        return npc;
    }

    @Override
    public BigNumber getRequired(TalkWithNpcRequirement requirement) {
        return new BigNumber(1);
    }

    @Override
    public BigNumber getCompleted(GuideRequirementContext context,
                                  TalkWithNpcRequirement requirement) {
        SimulatorPlayer target = context.getPlayer();
        GuideState guideState = target.getGuideState();
        return guideState.getProgress(requirement.getId());
    }

    @Override
    public Description getDescription(GuideRequirementContext context,
                                      TalkWithNpcRequirement requirement) {
        String npcName;
        if (requirement.getDialog() != null) {
            npcName = requirement.getDialog().getTitle();
        } else {
            VanillaDialogProperties vanillaDialog = requirement.getVanillaDialog();
            Color speakerColor = vanillaDialog.getSpeakerColor();
            String nameColor = speakerColor == null ? "" : "¨" + speakerColor.getHexRGB();
            npcName = nameColor + vanillaDialog.getSpeakerName();
        }

        return Description.builder()
                .displayName("Поговорите с %s".formatted(npcName))
                .info("Поговорите с %s".formatted(npcName))
                .build();
    }

    @Override
    public Location getTargetLocation(TalkWithNpcRequirement requirement) {
        return getNpc(requirement.getNpcKey()).getLocation();
    }

}
