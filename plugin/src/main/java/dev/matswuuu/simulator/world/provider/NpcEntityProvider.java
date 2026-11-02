package dev.matswuuu.simulator.world.provider;

import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.world.NpcWorldEntity;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.WorldEntity;
import dev.matswuuu.simulator.world.config.SimulatorWorldDefinition;
import dev.matswuuu.simulator.world.config.worldentity.NpcMetadataDefinition;
import dev.matswuuu.world.BaseWorld;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.flexiblenpc.IFlexibleNPCManager;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.common.NpcData;
import org.bukkit.World;

import java.util.List;
import java.util.Objects;

public class NpcEntityProvider implements WorldEntityProvider {

    private static final String ENTITY_KEY = "worldEntity";

    private NpcWorldEntity getMetadata(FlexibleNPC npc,
                                       NpcMetadataDefinition definition) {
        NpcWorldEntity metadata = new NpcWorldEntity();
        NpcData npcData = npc.getNpcData();
        metadata.setDisplayName(npcData.getCustomName());
        metadata.setDisplay(definition.getDisplay());
        metadata.setDescription(definition.getDescription());
        metadata.setLocation(MessageUtils.toArray(npc.getLocation()));
        metadata.setMenuDisplay(definition.getMenuDisplay());
        return metadata;
    }

    @Override
    public List<? extends WorldEntity> getEntities(SimulatorWorldDefinition worldDefinition,
                                                   SimulatorWorld simulatorWorld) {
        BaseWorld map = simulatorWorld.getMap();
        World world = map.getWorld();

        IFlexibleNPCManager npcManager = Wada.get().getFlexibleNPCManager();
        return npcManager.getNpcById().values().stream()
                .filter(npc -> npc.getLocation().getWorld() == world)
                .filter(npc -> npc.hasMetadata(ENTITY_KEY))
                .map(npc -> {
                    String id = npc.getString(ENTITY_KEY);
                    return worldDefinition.<NpcMetadataDefinition>getEntityMetadata(id)
                            .map(definition -> getMetadata(npc, definition))
                            .orElse(null);
                })
                .filter(Objects::nonNull)
                .toList();
    }

}
