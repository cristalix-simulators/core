package dev.matswuuu.simulator.tutorial.hint.resolver;

import dev.matswuuu.simulator.tutorial.hint.EntityHint;
import dev.matswuuu.simulator.tutorial.hint.EntityHintData;
import dev.matswuuu.simulator.util.MessageUtils;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.flexiblenpc.IFlexibleNPCManager;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import gg.cristalix.wada.component.flexiblenpc.common.NpcData;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.Location;

import java.util.Objects;

public class EntityHintTargetResolver implements HintTargetResolver<EntityHint> {

    private FlexibleNPC resolveNpc(EntityHint hint) {
        String objectKey = hint.getObjectKey();
        if (StringUtils.isNotBlank(objectKey)) {
            FlexibleNPC byKey = (FlexibleNPC) Wada.get().getWorldObjectManager().findObjectByKey(objectKey);
            if (byKey != null) {
                return byKey;
            }
        }

        return Wada.get().getFlexibleNPCManager().getNpcById().values().stream()
                .filter(npc -> Objects.equals(npc.getString(hint.getMetadataKey()), hint.getMetadataValue()))
                .findFirst()
                .orElse(null);
    }

    @Override
    public EntityHintData resolveTarget(EntityHint hint) {
        FlexibleNPC npc = resolveNpc(hint);
        if (npc == null) {
            throw new RuntimeException("Unable to resolve hints target entity");
        }

        NpcData npcData = npc.getNpcData();
        Location location = npc.getLocation();
        EntityHintData data = new EntityHintData();
        data.setPos(MessageUtils.toArray(location));
        data.setSize(new double[]{npcData.getHitboxWidth(), npcData.getHitboxHeight(), npcData.getHitboxWidth()});
        data.setShowPathArrow(hint.isShowPathArrow());
        data.setShowMarker(hint.isShowMarker());
        data.setShowWaypointArrow(hint.isShowWaypointArrow());
        return data;
    }

}
