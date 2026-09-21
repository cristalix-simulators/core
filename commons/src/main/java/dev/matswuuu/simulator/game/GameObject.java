package dev.matswuuu.simulator.game;

import dev.matswuuu.simulator.TypeRegistry;
import dev.matswuuu.simulator.visual.display.Display;

import java.util.Collections;
import java.util.List;

public interface GameObject {

    TypeRegistry<GameObject> REGISTRY = new TypeRegistry<>(GameObject.class);

    String getName();

    // Visible on the client
    String getDisplayName();

    default String getDisplayNameColor() {
        return "§a";
    }

    String getDescription();

    default List<String> getExtraDescription() {
        return Collections.emptyList();
    }

    default Display getDisplay() {
        return null;
    }

    default String getStackKey() {
        return getName();
    }
}
