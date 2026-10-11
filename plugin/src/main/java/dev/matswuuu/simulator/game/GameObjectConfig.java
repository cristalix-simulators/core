package dev.matswuuu.simulator.game;

import java.util.Collection;

public interface GameObjectConfig {

    Collection<? extends GameObjectDefinition<?>> getDefinitions();

}
