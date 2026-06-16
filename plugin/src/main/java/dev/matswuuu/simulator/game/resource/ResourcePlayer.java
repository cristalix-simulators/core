package dev.matswuuu.simulator.game.resource;

import java.util.Objects;

public interface ResourcePlayer {

    GameResource getResource(String name);

    void addResource(GameResource resource);

    default void addResource(String name, double value) {
        Objects.requireNonNull(name, "name");
        GameResource resource = getResource(name);
        if (resource == null) {
            throw new IllegalStateException("resource " + name + " not found");
        }
        resource.setValue(Math.max(0, resource.getValue() + value));
    }

}
