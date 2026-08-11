package dev.matswuuu.simulator.game.resource;

import dev.matswuuu.simulator.number.BigNumber;

import java.util.Objects;
import java.util.Optional;

public interface ResourcePlayer {

    Optional<GameResource> getResource(String name);

    default GameResource requireResource(String name) {
        return getResource(name)
                .orElseThrow(() -> new IllegalStateException("No resource was found for: %s".formatted(name)));
    }

    GameResource addResource(GameResource resource);

    default GameResource addResource(String name, BigNumber value) {
        GameResource resource = requireResource(name);
        BigNumber existingValue = resource.getValue();
        existingValue.add(value);
        existingValue.setMin(BigNumber.ZERO);
        return resource;
    }

    default GameResource addResource(String name, double value) {
        return addResource(name, new BigNumber(value));
    }

    default void subtractResource(String name, double value) {
        subtractResource(name, new BigNumber(value));
    }

    default void subtractResource(String name, BigNumber value) {
        GameResource resource = requireResource(name);
        BigNumber existingValue = resource.getValue();
        existingValue.subtract(value);
        existingValue.setMin(BigNumber.ZERO);
    }


}
