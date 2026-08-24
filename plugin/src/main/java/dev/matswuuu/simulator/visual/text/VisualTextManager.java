package dev.matswuuu.simulator.visual.text;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;

public class VisualTextManager {

    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;

    public VisualTextManager(VisualObjectService visualObjectService,
                             SimulatorWorldService worldService,
                             ConfigSupplier<VisualTextConfig> visualTextConfig) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        init(visualTextConfig.get());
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
        }
    }

}
