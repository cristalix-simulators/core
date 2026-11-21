package dev.matswuuu.simulator.tutorial.hint.resolver;

import dev.matswuuu.simulator.tutorial.hint.EntityHint;
import dev.matswuuu.simulator.tutorial.hint.HintData;
import dev.matswuuu.simulator.tutorial.hint.WorldHintData;
import dev.matswuuu.simulator.util.MessageUtils;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.flexiblenpc.IFlexibleNPCManager;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.common.NpcData;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Collection;
import java.util.Objects;
import java.util.Set;

public class EntityHintTargetResolver implements HintTargetResolver<EntityHint> {

    private Collection<FlexibleNPC> resolveNpc(EntityHint hint) {
        String objectKey = hint.getObjectKey();
        if (StringUtils.isNotBlank(objectKey)) {
            FlexibleNPC byKey = (FlexibleNPC) Wada.get().getWorldObjectManager().findObjectByKey(objectKey);
            if (byKey != null) {
                return Set.of(byKey);
            }
        }

        return Wada.get().getFlexibleNPCManager().getNpcById().values().stream()
                .filter(npc -> Objects.equals(npc.getString(hint.getMetadataKey()), hint.getMetadataValue()))
                .toList();
    }

    @Override
    public Collection<? extends HintData> resolveTargets(World world, EntityHint hint) {
        Collection<FlexibleNPC> npcs = resolveNpc(hint);
        if (npcs.isEmpty()) {
            throw new RuntimeException("Unable to resolve hints target entity");
        }

        return npcs.stream()
                .filter(npc -> npc.getLocation().getWorld() == world)
                .map(npc -> {
                    NpcData npcData = npc.getNpcData();
                    Location location = npc.getLocation();
                    WorldHintData data = new WorldHintData();
                    data.setPos(MessageUtils.toArray(location));
                    data.setSize(new double[]{npcData.getHitboxWidth(), npcData.getHitboxHeight(), npcData.getHitboxWidth()});
                    data.setTextSide(hint.getTextSide());
                    data.setShowPathArrow(hint.isShowPathArrow());
                    data.setShowMarker(hint.isShowMarker());
                    data.setShowWaypointArrow(hint.isShowWaypointArrow());
                    return data;
                })
                .toList();
    }

}
