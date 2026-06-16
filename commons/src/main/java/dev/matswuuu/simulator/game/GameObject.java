package dev.matswuuu.simulator.game;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.visual.ItemDisplay;
import dev.matswuuu.simulator.visual.ModelDisplay;
import dev.matswuuu.simulator.visual.TextureDisplay;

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

    default TextureDisplay getTextureDisplay() {
        return null;
    }

    default ItemDisplay getItemDisplay() {
        return null;
    }

    default ModelDisplay getModelDisplay() {
        return null;
    }

}
