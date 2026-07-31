package dev.matswuuu.simulator.visual.worlddisplay;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class WorldDisplayManager {

    private final Map<UUID, WorldDisplay> displays = new HashMap<>();
    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;

    public WorldDisplayManager(VisualObjectService visualObjectService,
                               SimulatorWorldService worldService,
                               ConfigSupplier<WorldDisplayConfig> worldDisplayConfig) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        init(worldDisplayConfig.get());
        worldDisplayConfig.onReload(this::clean, this::init);
    }

    private void init(WorldDisplayConfig config) {
        for (WorldDisplayDefinition definition : config.getDisplays()) {
            Location location = worldService.requireLocation(definition.getLocation());
            WorldDisplay display = new WorldDisplay(location);
            display.setLocationAndRotation(location);
            display.setModelDisplay(definition.getDisplay());
            display.setScale(definition.getScale());
            display.setSize(definition.getSize());
            visualObjectService.addVisualObjects(display);
            displays.put(display.getId(), display);
        }
    }

    private void clean(WorldDisplayConfig config) {
        visualObjectService.removeVisualObjects(displays.values());
        displays.clear();
    }

    public Optional<WorldDisplay> getDisplay(UUID displayId) {
        return Optional.ofNullable(displays.get(displayId));
    }

}