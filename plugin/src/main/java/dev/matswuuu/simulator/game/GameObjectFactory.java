package dev.matswuuu.simulator.game;

public interface GameObjectFactory<P, T extends GameObject> {

    Class<?> getDefinitionType();

    T create(P properties);

    void normalize(P properties, T object);

}
