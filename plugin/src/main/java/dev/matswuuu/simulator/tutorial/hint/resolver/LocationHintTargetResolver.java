package dev.matswuuu.simulator.tutorial.hint.resolver;

import dev.matswuuu.simulator.tutorial.hint.HintData;
import dev.matswuuu.simulator.tutorial.hint.LocationHint;
import dev.matswuuu.simulator.tutorial.hint.WorldHintData;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.world.AbstractWorldObject;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Collection;
import java.util.Set;

public class LocationHintTargetResolver implements HintTargetResolver<LocationHint> {

    private final SimulatorWorldService worldService;

    public LocationHintTargetResolver(SimulatorWorldService worldService) {
        this.worldService = worldService;
    }

    @Override
    public Collection<? extends HintData> resolveTargets(World world, LocationHint hint) {
        Location location = resolveLocation(hint);
        if (location.getWorld() != world) {
            return Set.of();
        }

        WorldHintData data = new WorldHintData();
        data.setPos(MessageUtils.toArray(location));
        data.setSize(hint.getSize());
        data.setOrigin(hint.getOrigin());
        data.setAlign(hint.getAlign());
        data.setRotation(hint.getRotation());
        data.setTextSide(hint.getTextSide());
        data.setShowPathArrow(hint.isShowPathArrow());
        data.setShowMarker(hint.isShowMarker());
        data.setShowWaypointArrow(hint.isShowWaypointArrow());
        return Set.of(data);
    }

    private Location resolveLocation(LocationHint hint) {
        String objectKey = hint.getObjectKey();
        if (objectKey != null && !objectKey.isBlank()) {
            AbstractWorldObject object = Wada.get().getWorldObjectManager().findObjectByKey(objectKey);
            if (object != null) {
                return object.getLocation();
            }
        }

        return worldService.requireLocation(hint.getPoint());
    }

}
