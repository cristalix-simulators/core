package dev.matswuuu.simulator.visual.worlddisplay;

import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class WorldDisplayManager implements VisualManager<WorldDisplayData, WorldDisplay> {

    private final Map<UUID, WorldDisplay> displays = new HashMap<>();

    @Override
    public String getType() {
        return WorldDisplayData.TYPE;
    }

    @Override
    public WorldDisplay getVisualObject(UUID id) {
        return displays.get(id);
    }

    @Override
    public void add(WorldDisplayData data) {
        WorldDisplay display = new WorldDisplay();
        display.setObjectId(data.getId());
        display.apply(data);

        WorldContext.add(display);
        displays.put(data.getId(), display);
    }

    @Override
    public void remove(WorldDisplay display) {
        WorldContext.remove(display);
        displays.remove(display.getObjectId());
    }

    @Override
    public void update(WorldDisplay display, WorldDisplayData data) {
        display.apply(data);
    }

}