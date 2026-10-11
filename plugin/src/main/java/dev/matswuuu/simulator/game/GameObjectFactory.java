package dev.matswuuu.simulator.game;

import dev.matswuuu.simulator.player.SimulatorPlayer;

public interface GameObjectFactory<P, T extends GameObject> {

    Class<?> getDefinitionType();

    T create(P definition);

    default T create(P definition, SimulatorPlayer simulatorPlayer) {
        return create(definition);
    }

    void normalize(P definition, T object);

}
