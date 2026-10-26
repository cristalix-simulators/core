package dev.matswuuu.simulator.tutorial.handler;

import dev.matswuuu.simulator.tutorial.WorldHintElement;
import dev.matswuuu.simulator.tutorial.hint.LocationHintData;
import dev.matswuuu.simulator.util.MessageUtils;
import gg.cristalix.enginex.math.V3;

/**
 * Shows a world hint at a fixed location.
 */
public class LocationTutorialHintHandler extends WorldTutorialHintHandler<LocationHintData> {

    @Override
    protected WorldHintElement createElement(LocationHintData hintData) {
        WorldHintElement element = new WorldHintElement();
        element.setTargetLocation(getLocation(hintData));
        return element;
    }

    @Override
    protected V3 getLocation(LocationHintData hintData) {
        return MessageUtils.from(hintData.getPos());
    }

}
