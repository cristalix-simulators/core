package dev.matswuuu.simulator.tutorial.handler;

import dev.matswuuu.simulator.tutorial.WorldHintElement;
import dev.matswuuu.simulator.tutorial.hint.EntityHintData;
import dev.xdark.clientapi.entity.Entity;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.V3;

/**
 * Shows a world hint over an entity.
 */
public class EntityTutorialHintHandler extends WorldTutorialHintHandler<EntityHintData> {

    @Override
    protected WorldHintElement createElement(EntityHintData hintData) {
        Entity entity = getEntity(hintData);
        if (entity == null) return null;

        WorldHintElement element = new WorldHintElement();
        element.setTargetEntity(entity);
        return element;
    }

    @Override
    protected V3 getLocation(EntityHintData hintData) {
        Entity entity = getEntity(hintData);
        return new V3(entity.getX(), entity.getY(), entity.getZ());
    }

    private Entity getEntity(EntityHintData hintData) {
        return Enginex.getWorld().getEntity(hintData.getEntityId());
    }

}
