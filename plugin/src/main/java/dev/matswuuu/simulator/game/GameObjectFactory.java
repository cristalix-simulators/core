package dev.matswuuu.simulator.game;

public interface GameObjectFactory<P, T extends GameObject> {

    Class<?> getDefinitionType();

    T create(P definition);

    void normalize(P definition, T object);

}
