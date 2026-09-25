package dev.matswuuu.simulator.guide.requirement.handler;

import dev.matswuuu.config.wada.vanilladialog.VanillaDialogProperties;
import dev.matswuuu.simulator.guide.TargetProvider;
import dev.matswuuu.simulator.guide.requirement.TalkWithNpcRequirement;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requriement.context.RequirementContext;
import dev.matswuuu.simulator.requriement.handler.AbstractRequirementHandler;
import dev.matswuuu.simulator.util.Description;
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
    public Description getDescription(RequirementContext context,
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
