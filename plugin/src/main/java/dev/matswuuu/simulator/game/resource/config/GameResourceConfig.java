package dev.matswuuu.simulator.game.resource.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

@Data
public class GameResourceConfig implements GameObjectConfig {

    @NotEmpty
    private Set<@Valid GameResourceDefinition> resources;
    @NotNull
    private Map<String, Double> initialResources = Collections.emptyMap();

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return resources;
    }

}
