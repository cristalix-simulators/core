package dev.matswuuu.simulator.game.resource;

import dev.matswuuu.simulator.number.BigNumber;

import java.util.Objects;

public interface ResourcePlayer {

    GameResource getResource(String name);

    void addResource(GameResource resource);

    default void addResource(String name, double value) {
        addResource(name, new BigNumber(value));
    }

    default void addResource(String name, BigNumber value) {
        Objects.requireNonNull(name, "name");
        GameResource resource = getResource(name);
        if (resource == null) {
            throw new IllegalStateException("resource " + name + " not found");
        }

        BigNumber existingValue = resource.getValue();
        existingValue.add(value);
        existingValue.setMin(BigNumber.ZERO);
    }

    default void subtractResource(String name, double value) {
        subtractResource(name, new BigNumber(value));
    }

    default void subtractResource(String name, BigNumber value) {
        Objects.requireNonNull(name, "name");
        GameResource resource = getResource(name);
        if (resource == null) {
            throw new IllegalStateException("resource " + name + " not found");
        }

        BigNumber existingValue = resource.getValue();
        existingValue.subtract(value);
        existingValue.setMin(BigNumber.ZERO);
    }


}
