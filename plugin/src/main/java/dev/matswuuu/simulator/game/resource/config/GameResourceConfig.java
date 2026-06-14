package dev.matswuuu.simulator.game.resource.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Collection;
import java.util.Set;

@Data
public class GameResourceConfig implements GameObjectConfig {

    @NotEmpty
    private Set<GameResourceDefinition> resources;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return resources;
    }

}
