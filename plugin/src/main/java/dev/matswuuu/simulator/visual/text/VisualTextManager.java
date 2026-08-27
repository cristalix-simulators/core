package dev.matswuuu.simulator.visual.text;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class VisualTextManager {

    private final Map<UUID, VisualText> texts = new HashMap<>();
    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;

    public VisualTextManager(VisualObjectService visualObjectService,
                             SimulatorWorldService worldService,
                             ConfigSupplier<VisualTextConfig> visualTextConfig) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        init(visualTextConfig.get());
        visualTextConfig.onReload(this::clean, this::init);
    }

    private void init(VisualTextConfig visualTextConfig) {
        for (VisualTextDefinition text : visualTextConfig.getTexts()) {
            Location location = worldService.requireLocation(text.getLocation());
            VisualText visualText = new VisualText(location);
            visualText.setLocationAndRotation(location);
            visualText.setText(text.getText());
            visualText.setScale(text.getScale());
            visualText.setKey(text.getKey());
            visualObjectService.addVisualObjects(visualText);
            texts.put(visualText.getId(), visualText);
        }
    }

    private void clean(VisualTextConfig config) {
        visualObjectService.removeVisualObjects(texts.values());
        texts.clear();
    }

}
