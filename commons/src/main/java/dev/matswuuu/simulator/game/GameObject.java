package dev.matswuuu.simulator.game;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;

import java.util.Collections;
import java.util.List;

public interface GameObject {

    TypeRegistry<GameObject> REGISTRY = new TypeRegistry<>(GameObject.class);

    String getName();

    // Visible on the client
    String getDisplayName();

    String getDescription();

    default List<String> getExtraDescription() {
        return Collections.emptyList();
    }

    default Display getDisplay() {
        return null;
    }

}
