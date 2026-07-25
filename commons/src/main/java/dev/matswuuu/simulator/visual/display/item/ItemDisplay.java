package dev.matswuuu.simulator.visual.display.item;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;

public interface ItemDisplay extends Display {

    TypeRegistry<ItemDisplay> REGISTRY = new TypeRegistry<>(ItemDisplay.class);

    // Generic because ItemStack are different on client and server
    <T> T getItem();

    default boolean isValid() {
        return getItem() != null;
    }

}
