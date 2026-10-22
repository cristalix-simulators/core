package dev.matswuuu.simulator.requirement.handler.world;

import dev.matswuuu.config.wada.vanilladialog.VanillaDialogProperties;
import dev.matswuuu.simulator.guide.TargetProvider;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.requirement.config.world.TalkWithNpcRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementContext;
import dev.matswuuu.simulator.requirement.handler.AbstractRequirementHandler;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.Color;
import gg.cristalix.wada.common.world.IWorldObjectManager;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import org.bukkit.Location;

public class TalkWithNpcRequirementHandler
        extends AbstractRequirementHandler<RequirementContext, TalkWithNpcRequirement>
        implements TargetProvider<TalkWithNpcRequirement> {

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
    public RequirementDescription getDescription(RequirementContext context,
                                      TalkWithNpcRequirement requirement) {
        String npcName;
        if (requirement.getDialog() != null) {
            npcName = requirement.getDialog().getTitle();
        } else {
            VanillaDialogProperties vanillaDialog = requirement.getVanillaDialog();
            Color speakerColor = vanillaDialog.getSpeakerColor();
            String nameColor = speakerColor == null ? "" : "¨" + speakerColor.getHexRGB();
            npcName = SimulatorI18n.of(SimulatorI18n.REQUIREMENT_TALK_WITH_NPC_NAME, nameColor, vanillaDialog.getSpeakerName());
        }

        return RequirementDescription.builder()
                .displayName(SimulatorI18n.of(SimulatorI18n.REQUIREMENT_TALK_WITH_NPC, npcName))
                .build();
    }

    @Override
    public Location getTargetLocation(TalkWithNpcRequirement requirement) {
        return getNpc(requirement.getNpcKey()).getLocation();
    }

}
