package dev.matswuuu.simulator.visual.display;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.visual.display.text.TextDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;

public interface Display {

    TypeRegistry<Display> REGISTRY = new TypeRegistry<>(Display.class, map -> {
        map.put(TextureDisplay.TYPE, TextureDisplay.class);
        map.put(ModelDisplay.TYPE, ModelDisplay.class);
        map.put(TextDisplay.TYPE, TextureDisplay.class);
    });

    Display copy();

}
