package dev.matswuuu.simulator.visual.tutorial;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.Location;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class TutorialButtonManager {

    private final VisualObjectService visualObjectService;
    private final SimulatorWorldService worldService;
    private final Map<UUID, TutorialButton> buttons = new HashMap<>();

    public TutorialButtonManager(VisualObjectService visualObjectService,
                                 SimulatorWorldService worldService,
                                 ConfigSupplier<TutorialButtonConfig> tutorialButtonConfig) {
        this.visualObjectService = visualObjectService;
        this.worldService = worldService;
        init(tutorialButtonConfig.get());
    }

    private void init(TutorialButtonConfig tutorialButtonConfig) {
        if (tutorialButtonConfig.getButtons() == null) {
            return;
        }
        for (TutorialButtonDefinition button : tutorialButtonConfig.getButtons()) {
            Location location = worldService.requireLocation(button.getLocation());
            TutorialButton tutorialButton = new TutorialButton(location);
            tutorialButton.setLocationAndRotation(location);
            tutorialButton.setKey(button.getKey());
            visualObjectService.addVisualObjects(tutorialButton);
            buttons.put(tutorialButton.getId(), tutorialButton);
        }
    }

    public Optional<TutorialButton> getButton(UUID buttonId) {
        return Optional.ofNullable(buttons.get(buttonId));
    }

}
