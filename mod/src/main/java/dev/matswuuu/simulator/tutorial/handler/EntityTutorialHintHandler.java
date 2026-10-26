package dev.matswuuu.simulator.tutorial.handler;

import dev.matswuuu.simulator.tutorial.WorldHintElement;
import dev.matswuuu.simulator.tutorial.hint.EntityHintData;
import dev.matswuuu.simulator.tutorial.hint.HintData;
import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.entity.EntityLiving;
import gg.cristalix.enginex.Enginex;

import java.util.HashMap;
import java.util.Map;

public class EntityTutorialHintHandler implements TutorialHintHandler<EntityHintData> {

    private final Map<EntityHintData, WorldHintElement> elements = new HashMap<>();

    @Override
    public void showHint(EntityHintData hintData) {
        removeHint(hintData);

        int entityId = hintData.getEntityId();
        Entity entity = Enginex.getWorld().getEntity(entityId);
        if (entity == null) return;

        WorldHintElement element = new WorldHintElement();
        element.setTargetEntity(entity);
        element.getText()
                .setValue(hintData.getText());
        element.start();
        elements.put(hintData, element);
    }

    @Override
    public void removeHint(EntityHintData hintData) {
        WorldHintElement element = elements.remove(hintData);
        if (element != null) {
            element.remove();
        }
    }

}
