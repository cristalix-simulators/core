package dev.matswuuu.simulator.tutorial.hint.resolver;

import dev.matswuuu.simulator.tutorial.hint.LocationHint;
import dev.matswuuu.simulator.tutorial.hint.LocationHintData;
import dev.matswuuu.simulator.util.MessageUtils;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.world.AbstractWorldObject;
import org.bukkit.Location;

public class LocationHintTargetResolver implements HintTargetResolver<LocationHint> {

    @Override
    public LocationHintData resolveTarget(LocationHint hint) {
        AbstractWorldObject object = Wada.get().getWorldObjectManager().findObjectByKey(hint.getObjectKey());
        if (object == null) {
            throw new RuntimeException("Unable to resolve hints target world object: %s".formatted(hint.getObjectKey()));
        }

        Location location = object.getLocation();
        LocationHintData data = new LocationHintData();
        data.setPos(MessageUtils.toArray(location));
        data.setSize(hint.getSize());
        data.setShowPathArrow(hint.isShowPathArrow());
        data.setShowMarker(hint.isShowMarker());
        data.setShowWaypointArrow(hint.isShowWaypointArrow());
        return data;
    }

}
