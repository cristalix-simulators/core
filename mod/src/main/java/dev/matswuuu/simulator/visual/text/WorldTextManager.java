package dev.matswuuu.simulator.visual.text;

import dev.matswuuu.simulator.visual.VisualManager;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class WorldTextManager implements VisualManager<WorldTextData, WorldText> {

    private final Map<UUID, WorldText> texts = new HashMap<>();

    @Override
    public String getType() {
        return WorldTextData.TYPE;
    }

    @Override
    public WorldText getVisualObject(UUID id) {
        return texts.get(id);
    }

    @Override
    public void add(WorldTextData visualData) {
        WorldText worldText = new WorldText(visualData.getId());
        update(worldText, visualData);

        texts.put(visualData.getId(), worldText);
        WorldContext.add(worldText);
    }

    @Override
    public void remove(WorldText visualObject) {
        WorldText worldText = texts.remove(visualObject.getObjectId());
        WorldContext.remove(worldText);
    }

    @Override
    public void update(WorldText visualObject, WorldTextData visualData) {
        visualObject.applyData(visualData);
    }

}
