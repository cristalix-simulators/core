package dev.matswuuu.simulator.game;

import lombok.AccessLevel;
import lombok.Setter;

import java.util.Collection;
import java.util.Collections;

public abstract class GameObjectProvider {

    private Collection<? extends GameObjectDefinition<?>> definitions = Collections.emptySet();
    @Setter(AccessLevel.PROTECTED)
    private boolean dirty;

    public GameObjectProvider() {

    }

    protected abstract Collection<? extends GameObjectDefinition<?>> createDefinitions();

    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        if (dirty) {
            this.definitions = createDefinitions();
            setDirty(false);
        }
        return definitions;
    }

}
