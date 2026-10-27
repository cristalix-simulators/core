package dev.matswuuu.simulator.tutorial.hint.resolver;

import dev.matswuuu.simulator.tutorial.hint.HintData;
import dev.matswuuu.simulator.tutorial.hint.LocationHint;
import dev.matswuuu.simulator.tutorial.hint.WorldHintData;
import dev.matswuuu.simulator.util.MessageUtils;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.world.AbstractWorldObject;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Collection;
import java.util.Set;

public class LocationHintTargetResolver implements HintTargetResolver<LocationHint> {

    @Override
    public Collection<? extends HintData> resolveTargets(World world, LocationHint hint) {
        AbstractWorldObject object = Wada.get().getWorldObjectManager().findObjectByKey(hint.getObjectKey());
        if (object == null) {
            throw new RuntimeException("Unable to resolve hints target world object: %s".formatted(hint.getObjectKey()));
        }

        Location location = object.getLocation();
        WorldHintData data = new WorldHintData();
        data.setPos(MessageUtils.toArray(location));
        data.setSize(hint.getSize());
        data.setShowPathArrow(hint.isShowPathArrow());
        data.setShowMarker(hint.isShowMarker());
        data.setShowWaypointArrow(hint.isShowWaypointArrow());
        return Set.of(data);
    }

}
