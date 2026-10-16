package dev.matswuuu.simulator.game;

import dev.matswuuu.simulator.visual.display.Display;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public interface GameObjectDefinition<T extends GameObject> {

    String getName();

    String getDisplayName();

    String getDescription();

    default List<String> getExtraDescription() {
        return Collections.emptyList();
    }

    default boolean supports(GameObject object) {
        return Objects.equals(object.getName(), getName());
    }

    default Display getDisplay() {
        return null;
    }

}
